import {Component, effect, HostListener, input, output, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-modal-reorder-confirm',
  standalone: true,
  imports: [
    CommonModule,
    MatButtonModule,
    MatIconModule,
    TranslatePipe
  ],
  templateUrl: './app-modal-reorder-confirm.component.html',
  styleUrls: ['./app-modal-reorder-confirm.component.scss']
})
export class AppModalReorderConfirmComponent {
  // --- Inputs ---
  isVisible = input.required<boolean>();
  priority = input.required<number>();

  // --- Outputs ---
  confirm = output<boolean>();

  // --- Lógica de Animação ---
  overlayVisible = signal(false);
  containerVisible = signal(false);

  constructor() {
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
  onConfirm(): void {
    this.confirm.emit(true);
  }

  onCancel(): void {
    this.confirm.emit(false);
  }

  onBackdropClick(): void {
    this.confirm.emit(false);
  }

  onContentClick(event: MouseEvent): void {
    event.stopPropagation();
  }

  @HostListener('document:keydown.escape')
  onEscapeKey(): void {
    if (this.isVisible()) {
      this.confirm.emit(false);
    }
  }
}
