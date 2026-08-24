import {Component, effect, HostListener, input, output, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-modal-priority',
  standalone: true,
  imports: [
    CommonModule,
    MatButtonModule,
    MatIconModule,
    TranslatePipe
  ],
  templateUrl: './app-modal-priority.component.html',
  styleUrls: ['./app-modal-priority.component.scss']
})
export class AppModalPriorityComponent {
  // --- Entradas e Saídas ---
  isVisible = input.required<boolean>();
  priority = input.required<number>();
  close = output<string | null>();

  // --- Signals para Animação ---
  overlayVisible = signal(false);
  containerVisible = signal(false);

  constructor() {
    // Reage à mudança de visibilidade para disparar a animação
    effect(() => {
      if (this.isVisible()) {
        // Atraso mínimo para garantir que o elemento está no DOM antes de animar
        setTimeout(() => {
          this.overlayVisible.set(true);
          // Atraso um pouco maior para a animação do container parecer mais fluida
          setTimeout(() => this.containerVisible.set(true), 50);
        }, 10);
      } else {
        // Reseta os signals ao fechar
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
}
