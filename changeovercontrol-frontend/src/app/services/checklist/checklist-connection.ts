import {inject, Injectable, OnDestroy} from '@angular/core';
import {ChecklistCardData, ChecklistExecutionService, ChecklistsApiResponse} from './checklist-execution-service';

@Injectable({
  providedIn: 'root',
})
export class ChecklistConnection implements OnDestroy {
  private readonly stateService = inject(ChecklistExecutionService);
  private eventSource: EventSource | null = null;

  connect(url: string): void {
    this.disconnect();

    this.eventSource = new EventSource(url);

    this.eventSource.addEventListener('init', (event: MessageEvent) => {
      const response: ChecklistsApiResponse = JSON.parse(event.data);
      this.stateService.setAll(response.checklists);
    });

    this.eventSource.addEventListener('checklist-update', (event: MessageEvent) => {
      const updated: ChecklistCardData = JSON.parse(event.data);
      this.stateService.updateOne(updated);
    });

    this.eventSource.onerror = (err) => {
      console.error('[SSE] Erro na conexão:', err);
      this.reconnect(url);
    };
  }

  private reconnect(url: string, delayMs = 3000): void {
    this.disconnect();
    setTimeout(() => this.connect(url), delayMs);
  }

  disconnect(): void {
    this.eventSource?.close();
    this.eventSource = null;
  }

  ngOnDestroy(): void {
    this.disconnect();
  }

}
