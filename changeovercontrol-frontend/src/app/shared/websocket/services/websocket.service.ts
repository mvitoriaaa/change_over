import {inject, Injectable, signal, WritableSignal} from '@angular/core';
import {Observable, Subject} from 'rxjs';
import {AuthService} from '../../../services/auth.service';
import {WebSocketMessageMap} from '../interfaces/websocket-messages';
import {WebsocketTopics} from '../enums/websocket-topics';
import {environment} from '../../../../environments/environment.development';
import {NotificationService} from '../../../services/notification-service';
import {Client, IMessage, StompSubscription} from '@stomp/stompjs';
import {TranslateService} from '@ngx-translate/core';

@Injectable({
  providedIn: 'root'
})
export class WebsocketService {
  private stompClient: Client;
  private authService = inject(AuthService);
  private translateService = inject(TranslateService);
  private messageSubjects = new Map<string, Subject<any>>();
  private subscriptions = new Map<string, StompSubscription>();
  private readonly _notificationService: NotificationService = inject(NotificationService);
  private topics: WebsocketTopics[] = [];
  public isConnected = signal(false);
  public canRetry: WritableSignal<boolean> = signal(false);
  private readonly _showDisconnectMessage: WritableSignal<boolean> = signal(false);

  constructor() {
    const websocketUrl = environment.websocketUrl;

    this.stompClient = new Client({
      webSocketFactory: () => new WebSocket(websocketUrl),
      reconnectDelay: 5000,
      debug: (str: any) => {
      },
      onConnect: () => {
        this._notificationService.showSuccess(
          this.translateService.instant('websocket.connection.established')
        );
        this.isConnected.set(true);
        this._showDisconnectMessage.set(true);
        this.resubscribeToStoredTopics();
      },
      onDisconnect: () => {
        this.isConnected.set(false);
      },
      onWebSocketClose: (event) => {
        if (this.canRetry() && this._showDisconnectMessage()) {
          this._notificationService.showWarning(
            this.translateService.instant('websocket.connection.lost')
          );
          this._showDisconnectMessage.set(false);
        }
      },
      onStompError: (frame) => {
        console.error('[WebSocket Service] Erro no STOMP:', {
          message: frame.headers['message'],
          details: frame.body
        });
      },
    });
  }

  private async resubscribeToStoredTopics(): Promise<void> {
    for (const topic of this.topics) {
      await this.subscribeToTopic(topic);
    }
  }

  private async subscribeToTopic(topic: WebsocketTopics): Promise<void> {
    if (!this.messageSubjects.has(topic)) {
      this.messageSubjects.set(topic, new Subject<any>());
    }

    if (!this.stompClient.connected) return;

    const subscription = this.stompClient.subscribe(topic, (message: IMessage) => {
      try {
        const parsedMessage = JSON.parse(message.body);
        const subject = this.messageSubjects.get(topic);
        if (subject) {
          subject.next(parsedMessage);
        }
      } catch (error) {
        console.error(`[WebSocket Service] Erro ao processar mensagem do tópico ${topic}:`, error);
      }
    });

    this.subscriptions.set(topic, subscription);
  }

  public async subscribeToTopics(...topics: WebsocketTopics[]): Promise<void> {
    for (const topic of topics) {
      if (!this.topics.includes(topic)) {
        this.topics.push(topic);
        await this.subscribeToTopic(topic);
      }
    }
  }

  public async unsubscribeFromTopics(...topics: WebsocketTopics[]): Promise<void> {
    for (const topic of topics) {
      const subscription = this.subscriptions.get(topic);
      if (subscription) {
        subscription.unsubscribe();
        this.subscriptions.delete(topic);
      }

      const subject = this.messageSubjects.get(topic);
      if (subject) {
        subject.complete();
        this.messageSubjects.delete(topic);
      }

      this.topics = this.topics.filter(t => t !== topic);
    }
  }

  public getTopicObservable<T extends keyof WebSocketMessageMap>(topic: T): Observable<WebSocketMessageMap[T]> {
    if (!this.messageSubjects.has(topic)) {
      this.messageSubjects.set(topic, new Subject<WebSocketMessageMap[T]>());
      this.subscribeToTopics(topic as WebsocketTopics).catch(error => {
        console.error('[WebSocket Service] Erro ao subscrever tópico:', error);
      });
    }
    return this.messageSubjects.get(topic)!.asObservable();
  }

  public async connect(): Promise<void> {
    const token = this.authService.getToken();

    if (token && !this.stompClient.active) {
      this.stompClient.connectHeaders = {'Authorization': `Bearer ${token}`};
      await this.stompClient.activate();
    }
  }

  public async disconnect(): Promise<void> {
    if (this.stompClient.active) {
      await this.stompClient.deactivate();
    }

    this.subscriptions.forEach(subscription => subscription.unsubscribe());
    this.subscriptions.clear();
    this.messageSubjects.forEach(subject => subject.complete());
    this.messageSubjects.clear();
    this.topics = [];
  }
}
