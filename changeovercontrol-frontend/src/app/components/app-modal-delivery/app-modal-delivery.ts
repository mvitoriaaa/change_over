import {Component, effect, HostListener, input, output, signal} from '@angular/core';
import {MatFormField, MatLabel} from '@angular/material/form-field';
import {MatInput} from '@angular/material/input';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';

@Component({
  selector: 'app-modal-delivery',
  imports: [
    MatFormField,
    MatLabel,
    MatInput,
    ReactiveFormsModule
  ],
  templateUrl: './app-modal-delivery.html',
  styleUrl: './app-modal-delivery.scss'
})
export class AppModalDelivery {
  constructor(
    private fb: FormBuilder
  ) {
    // Criar o FormGroup com validações

    this.deliveryForm = this.fb.group({
      deliveryPercentage: ['', [Validators.required, Validators.min(0), Validators.max(100)]],
      justification: ['', [Validators.required, Validators.minLength(3)]]
    });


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
        this.deliveryForm.reset();
      }
    });
  }

  deliveryForm: FormGroup;

  // --- Entradas e Saídas ---
  isVisible = input.required<boolean>();
  priority = input.required<number>();
  close = output<string | null>();
  confirm = output<{ deliveryPercentage: number, justification: string } | null>();

  // --- Signals para Animação ---
  overlayVisible = signal(false);
  containerVisible = signal(false);

  // --- Getters para acessar os controles ---
  get percentageControl() {
    return this.deliveryForm.get('percentage');
  }

  get justificationControl() {
    return this.deliveryForm.get('justification');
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

  onSubmit(event: Event): void {
    event.preventDefault();

    if (this.deliveryForm.valid) {
      const formValue = this.deliveryForm.value;
      this.confirm.emit({
        deliveryPercentage: formValue.deliveryPercentage,
        justification: formValue.justification
      });
    } else {
      // Marcar todos os campos como touched para mostrar os erros
      this.deliveryForm.markAllAsTouched();
    }
  }


  onCancel(): void {
    this.close.emit(null);
  }


  protected readonly event = event;
}
