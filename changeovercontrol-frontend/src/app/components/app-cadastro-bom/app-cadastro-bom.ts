import {Component, Inject, inject, signal} from '@angular/core';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatIconModule} from '@angular/material/icon';
import {AppTitleComponent} from '../app-tittle/app-title.component';
import {AppButtonComponent} from '../app-button/app-button.component';
import {BomService} from '../../services/bom-service';
import {AuthService} from '../../services/auth.service';
import {NotificationService} from '../../services/notification-service';
import {IBom} from '../../models/BillOfMaterials';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

export interface CadastroBomDialogData {
  onSuccess?: (bom: IBom) => void;
}

@Component({
  selector: 'app-cadastro-bom',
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
  templateUrl: './app-cadastro-bom.html',
  styleUrl: './app-cadastro-bom.scss',
})
export class AppCadastroBom {
  private readonly dialogRef = inject(MatDialogRef<AppCadastroBom>);
  private readonly fb = inject(FormBuilder);
  private readonly bomService = inject(BomService);
  private readonly authService = inject(AuthService);
  private readonly notificationService = inject(NotificationService);
  private readonly translate = inject(TranslateService);

  protected loading = signal(false);

  protected form: FormGroup = this.fb.group({
    partNumber: ['', [Validators.required, Validators.minLength(3)]],
    groups: [''],
  });

  constructor(@Inject(MAT_DIALOG_DATA) public data: CadastroBomDialogData) {}

  onSave(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const loggedUser = this.authService.getLoggedUser();
    const createUser = loggedUser?.registrationNumber ?? 'system';

    this.loading.set(true);
    this.bomService.createBom({
      partNumber: this.form.value.partNumber,
      groups: this.form.value.groups || undefined,
      createUser,
    }).subscribe({
      next: (bom) => {
        this.loading.set(false);
        this.data.onSuccess?.(bom);
        this.dialogRef.close(bom);
      },
      error: () => {
        this.loading.set(false);
        this.notificationService.showError(this.translate.instant('cadastroBom.errorCreate'));
      },
    });
  }

  onCancel(): void {
    this.dialogRef.close();
  }
}
