import {ChangeDetectionStrategy, Component, inject, signal} from '@angular/core';
import {NgOptimizedImage} from '@angular/common';
import {FormControl, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {PasswordService} from '../../services/password.service';
import {AppLogo} from '../../components/app-logo/app-logo';
import {AppLanguageButton} from '../../components/app-language-button/app-language-button';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {NotificationService} from '../../services/notification-service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [
    NgOptimizedImage,
    ReactiveFormsModule,
    RouterLink,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    AppLogo,
    AppLanguageButton,
    TranslatePipe,
  ],
  templateUrl: './forgot-password.html',
  styleUrl: './forgot-password.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForgotPasswordComponent {
  private readonly passwordService = inject(PasswordService);
  private readonly toast = inject(NotificationService);
  private readonly _translateService = inject(TranslateService);

  readonly isLoading = signal(false);
  readonly submitted = signal(false);

  readonly form = new FormGroup({
    registrationNumber: new FormControl('', [
      Validators.required,
      Validators.minLength(3),
    ]),
  });

  onSubmit(): void {
    if (this.form.invalid || this.isLoading()) return;
    this.isLoading.set(true);
    this.passwordService.forgotPassword(this.form.value.registrationNumber!).subscribe({
      next: () => {
        this.submitted.set(true);
        this.isLoading.set(false);
      },
      error: (err) => {
        if (err.status === 429) {
          this.toast.showWarning(this._translateService.instant('forgotPassword.errors.tooManyRequests'));
          this.isLoading.set(false);
          return;
        }
        if (err.status === 404) {
          this.toast.showError(this._translateService.instant('forgotPassword.errors.registrationNotFound'));
          this.isLoading.set(false);
          return;
        }
        if (err.status === 422) {
          this.toast.showError(this._translateService.instant('forgotPassword.errors.noFirstPassword'), 10000);
          this.isLoading.set(false);
          return;
        }
        // Always show success for other errors to prevent user enumeration
        this.submitted.set(true);
        this.isLoading.set(false);
      },
    });
  }
}
