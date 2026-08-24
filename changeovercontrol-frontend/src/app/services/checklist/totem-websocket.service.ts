import {Injectable, signal} from '@angular/core';
import {Observable, Subject} from 'rxjs';
import {Client, IMessage, StompSubscription} from '@stomp/stompjs';
import {environment} from '../../../environments/environment.development';
import {WebsocketTopics} from '../../shared/websocket/enums/websocket-topics';
import {WebSocketMessageMap} from '../../shared/websocket/interfaces/websocket-messages';

@Injectable({providedIn: 'root'})
export class TotemWebsocketService {
  private readonly stompClient: Client;
  private readonly messageSubjects = new Map<string, Subject<any>>();
  private readonly subscriptions = new Map<string, StompSubscription>();
  private topics: WebsocketTopics[] = [];
  public isConnected = signal(false);

  constructor() {
    this.stompClient = new Client({
      webSocketFactory: () => new WebSocket(environment.websocketUrl),
      reconnectDelay: 5000,
      debug: () => {},
      onConnect: () => {
        this.isConnected.set(true);
        this.resubscribeToStoredTopics();
      },
      onDisconnect: () => {
        this.isConnected.set(false);
      },
      onWebSocketClose: () => {
        console.warn('[Totem WebSocket] Conexão encerrada pelo servidor.');
      },
      onStompError: (frame) => {
        console.error('[Totem WebSocket] Erro no STOMP:', frame.headers['message']);
      }
    });
  }

  public async connect(): Promise<void> {
    if (!this.stompClient.active) {
      await this.stompClient.activate();
    }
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
        this.messageSubjects.get(topic)?.next(parsedMessage);
      } catch (error) {
        console.error('[Totem WebSocket] Erro ao processar mensagem:', error);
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
      this.subscriptions.get(topic)?.unsubscribe();
      this.subscriptions.delete(topic);
      this.messageSubjects.get(topic)?.complete();
      this.messageSubjects.delete(topic);
      this.topics = this.topics.filter(t => t !== topic);
    }
  }

  public getTopicObservable<T extends keyof WebSocketMessageMap>(topic: T): Observable<WebSocketMessageMap[T]> {
    if (!this.messageSubjects.has(topic)) {
      this.messageSubjects.set(topic, new Subject<WebSocketMessageMap[T]>());
      this.subscribeToTopics(topic as WebsocketTopics).catch(error => {
        console.error('[Totem WebSocket] Erro ao subscrever tópico:', error);
      });
    }
    return this.messageSubjects.get(topic)!.asObservable();
  }

  public async disconnect(): Promise<void> {
    if (this.stompClient.active) {
      await this.stompClient.deactivate();
    }
    this.subscriptions.forEach(s => s.unsubscribe());
    this.subscriptions.clear();
    this.messageSubjects.forEach(s => s.complete());
    this.messageSubjects.clear();
    this.topics = [];
  }
}
