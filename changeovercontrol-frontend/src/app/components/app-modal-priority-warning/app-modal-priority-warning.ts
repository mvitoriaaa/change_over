import {Component, effect, HostListener, input, output, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';

@Component({
  selector: 'app-modal-priority-warning',
  standalone: true,
  imports: [
    CommonModule,
    MatButtonModule,
    MatIconModule
  ],
  templateUrl: './app-modal-priority-warning.html',
  styleUrls: ['./app-modal-priority-warning.scss']
})
export class AppModalPriorityWarningComponent {
  // --- Entradas e Saídas (CORRETAS) ---
  isVisible = input.required<boolean>();
  currentPriority = input.required<number>();
  higherPriorityItems = input.required<any[]>();
  close = output<string | null>();

  // --- Signals para Animação ---
  overlayVisible = signal(false);
  containerVisible = signal(false);

  constructor() {
    // Reage à mudança de visibilidade para disparar a animação
    effect(() => {
      if (this.isVisible()) {
        setTimeout(() => {
          this.overlayVisible.set(true);
          setTimeout(() => this.containerVisible.set(true), 50);
        }, 10);
      } else {
        this.overlayVisible.set(false);
        this.containerVisible.set(false);
      }
    });
  }

  // --- Métodos de Evento ---
  onClose(result: string | null): void {
    this.close.emit(result);
  }

  onBackdropClick(): void {
    this.close.emit(null);
  }

  onContentClick(event: MouseEvent): void {
    event.stopPropagation();
  }

  @HostListener('document:keydown.escape')
  onEscapeKey(): void {
    if (this.isVisible()) {
      this.close.emit(null);
    }
  }

  // --- TrackBy function para o @for ---
  trackByFn(index: number, item: any): any {
    return item.id || index;
  }
}
