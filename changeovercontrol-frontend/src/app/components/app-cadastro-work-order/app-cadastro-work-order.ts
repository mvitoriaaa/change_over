import {Component, Inject, inject, signal} from '@angular/core';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatIconModule} from '@angular/material/icon';
import {AppTitleComponent} from '../app-tittle/app-title.component';
import {AppButtonComponent} from '../app-button/app-button.component';
import {WorkOrderService} from '../../services/work-order-service';
import {AuthService} from '../../services/auth.service';
import {NotificationService} from '../../services/notification-service';
import {ApiWorkOrder} from '../../models/workOrder';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

export interface CadastroWorkOrderDialogData {
  onSuccess?: (workOrder: ApiWorkOrder) => void;
}

@Component({
  selector: 'app-cadastro-work-order',
  imports: [
    AppTitleComponent,
    AppButtonComponent,
    MatDialogContent,
    MatDialogActions,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    ReactiveFormsModule,
    TranslatePipe,
  ],
  templateUrl: './app-cadastro-work-order.html',
  styleUrl: './app-cadastro-work-order.scss',
})
export class AppCadastroWorkOrder {
  private readonly dialogRef = inject(MatDialogRef<AppCadastroWorkOrder>);
  private readonly fb = inject(FormBuilder);
  private readonly workOrderService = inject(WorkOrderService);
  private readonly authService = inject(AuthService);
  private readonly notificationService = inject(NotificationService);
  private readonly translate = inject(TranslateService);

  protected loading = signal(false);

  protected form: FormGroup = this.fb.group({
    woSapNumber: ['', [Validators.required, Validators.minLength(3), Validators.pattern(/^\d+$/)]],
    partNumber: ['', [Validators.required, Validators.minLength(3)]],
    partNumberDescription: ['', [Validators.required, Validators.minLength(3)]],
    smtLine: ['', [Validators.required, Validators.minLength(3)]],
  });

  constructor(@Inject(MAT_DIALOG_DATA) public data: CadastroWorkOrderDialogData) {}

  onWoSapNumberInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const cleaned = input.value.replace(/\D/g, '');
    if (input.value !== cleaned) {
      this.form.get('woSapNumber')!.setValue(cleaned, { emitEvent: false });
      input.value = cleaned;
    }
  }

  onSave(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const loggedUser = this.authService.getLoggedUser();
    const userCreation = Number(loggedUser?.registrationNumber) || 0;

    const openedAt = new Date().toISOString().slice(0, 19).replace('T', ' ');

    this.loading.set(true);
    this.workOrderService.createWorkOrder({
      woNumber: null,
      woSapNumber: this.form.value.woSapNumber,
      partNumber: this.form.value.partNumber,
      partNumberDescription: this.form.value.partNumberDescription,
      smtLine: this.form.value.smtLine,
      userCreation,
      openedAt,
    }).subscribe({
      next: (workOrder) => {
        this.loading.set(false);
        this.data.onSuccess?.(workOrder);
        this.dialogRef.close(workOrder);
      },
      error: (error) => {
        this.loading.set(false);
        this.notificationService.showInfo(error.error.message);
      },
    });
  }

  onCancel(): void {
    this.dialogRef.close();
  }
}
