import {Component, inject, signal, WritableSignal} from '@angular/core';
import {CommonModule, NgOptimizedImage} from '@angular/common';
import {FormGroup} from '@angular/forms';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {FormPassword} from '../../components/app-form-password/app-form-password';
import {AuthService} from '../../services/auth.service';
import {NotificationService} from '../../services/notification-service';
import {HttpErrorResponse, HttpStatusCode} from '@angular/common/http';
import {AppLogo} from "../../components/app-logo/app-logo";
import {AppLanguageButton} from "../../components/app-language-button/app-language-button";
import {TranslatePipe} from '@ngx-translate/core';
import {LangService} from '../../services/lang-service';

@Component({
  selector: 'app-signup',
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
  templateUrl: './signup.html',
  styleUrl: './signup.scss'
})
export class SignupComponent {
  private readonly _router: Router = inject(Router);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly _activatedRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly notificationService: NotificationService = inject(NotificationService);
  private readonly langService: LangService = inject(LangService);

  public readonly loading: WritableSignal<boolean> = signal(false);
  public readonly passwordForm: WritableSignal<FormGroup> = signal(new FormGroup({}));
  public readonly token: WritableSignal<string> = signal('');
  public readonly pageTitle: WritableSignal<string> = signal('Cadastrar Senha');

  constructor() {
    this._authService.logout(undefined, false);
    this._activatedRoute.queryParams.subscribe(params => {
      const tokenValue = params['token'];
      if (tokenValue) {
        this.token.set(tokenValue);
      } else {
        this._router.navigate(['/invalid-link'], { queryParams: { context: 'signup' } });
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
        this.notificationService.showSuccess('Senha cadastrada.');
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
      [HttpStatusCode.BadRequest]: 'Erro de validação. Verifique sua senha.',
      [HttpStatusCode.Unauthorized]: 'Link inválido ou expirado.',
      [HttpStatusCode.InternalServerError]: 'Erro de Sistema. Contate o Admin.',
      0: 'Não foi possível conectar ao servidor. Tente novamente.',
    };

    const message = (statusCode !== null ? messages[statusCode] : null) ?? 'Erro inesperado. Contate o Admin.';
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
