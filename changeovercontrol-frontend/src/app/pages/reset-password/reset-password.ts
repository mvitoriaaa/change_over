import {Component, inject, signal, WritableSignal} from '@angular/core';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {CommonModule, NgOptimizedImage} from '@angular/common';
import {FormGroup} from '@angular/forms';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {FormPassword} from '../../components/app-form-password/app-form-password';
import {AuthService} from '../../services/auth.service';
import {NotificationService} from '../../services/notification-service';
import {HttpErrorResponse, HttpStatusCode} from '@angular/common/http';
import {AppLogo} from '../../components/app-logo/app-logo';
import {AppLanguageButton} from '../../components/app-language-button/app-language-button';

@Component({
  selector: 'app-reset-password',
  standalone: true,
  imports: [
    CommonModule,
    NgOptimizedImage,
    MatProgressSpinnerModule,
    FormPassword,
    AppLogo,
    AppLanguageButton,
    RouterLink,
    TranslatePipe,
  ],
  templateUrl: './reset-password.html',
  styleUrl: './reset-password.scss'
})
export class ResetPasswordComponent {
  private readonly _router: Router = inject(Router);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _activatedRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly notificationService: NotificationService = inject(NotificationService);
  private readonly _translateService: TranslateService = inject(TranslateService);

  public readonly loading: WritableSignal<boolean> = signal(false);
  public readonly passwordForm: WritableSignal<FormGroup> = signal(new FormGroup({}));
  public readonly token: WritableSignal<string> = signal('');

  constructor() {
    this._authService.logout(undefined, false);
    this._activatedRoute.queryParams.subscribe(params => {
      const tokenValue = params['token'];
      if (tokenValue) {
        this.token.set(tokenValue);
      } else {
        this._router.navigate(['/invalid-link'], { queryParams: { context: 'reset-password' } });
      }
    });
  }

  public onPasswordSubmit(password: string): void {
    if (!password) {
      return;
    }

    this.loading.set(true);

    this._authService.definePassword(this.token(), password)
      .then(() => {
        localStorage.setItem('passwordDefined', '1');
        this.notificationService.showSuccess(this._translateService.instant('resetPassword.success'));
        setTimeout(() => {
          this._router.navigate(['/login']);
        }, 1500);
      })
      .catch((error) => {
        this.handleError(error);
      })
      .finally(() => {
        this.loading.set(false);
      });
  }

  private handleError(error: unknown): void {
    const statusCode = this.extractErrorStatusCode(error);

    const messages: Partial<Record<number, string>> = {
      [HttpStatusCode.BadRequest]: this._translateService.instant('resetPassword.errors.validation'),
      [HttpStatusCode.Unauthorized]: this._translateService.instant('resetPassword.errors.invalidLink'),
      [HttpStatusCode.InternalServerError]: this._translateService.instant('resetPassword.errors.systemError'),
      0: this._translateService.instant('resetPassword.errors.connectionError'),
    };

    const message = (statusCode !== null ? messages[statusCode] : null) ?? this._translateService.instant('resetPassword.errors.unexpectedError');
    this.notificationService.showError(message);
  }

  private extractErrorStatusCode(error: any): number | null {
    if (error instanceof HttpErrorResponse) {
      return error.status;
    }

    if (error && typeof error === 'object' && 'status' in error) {
      const potentialError = error as { status?: unknown };
      if (typeof potentialError.status === 'number') {
        return potentialError.status;
      }
    }
    return null;
  }
}
