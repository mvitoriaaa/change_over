import {Component, computed, inject, signal, WritableSignal} from '@angular/core';
import {NgOptimizedImage} from '@angular/common';
import {FormLogin} from '../../components/app-form-login/app-form-login';
import {UI_MESSAGES} from '../../constants/ui-messages.constants';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {FormGroup} from '@angular/forms';
import {AuthCredentials, AuthService} from '../../services/auth.service';
import {HttpErrorResponse, HttpStatusCode} from '@angular/common/http';
import {NotificationService} from '../../services/notification-service';
import {LoadingComponent} from './loading/loading/loading';
import {User} from '../../services/user-service';
import {TranslatePipe} from '@ngx-translate/core';
import {AppLanguageButton} from '../../components/app-language-button/app-language-button';
import {AppLogo} from '../../components/app-logo/app-logo';
import {LangService} from '../../services/lang-service';
import {DeviceService} from '../../services/device/device.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    FormLogin,
    NgOptimizedImage,
    MatProgressSpinnerModule,
    LoadingComponent,
    TranslatePipe,
    AppLanguageButton,
    AppLogo,
    RouterLink,
  ],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class LoginComponent {
  private readonly _router: Router = inject(Router);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly langService: LangService = inject(LangService);
  private readonly _activatedRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly notificationService: NotificationService = inject(NotificationService);
  private readonly deviceService: DeviceService = inject(DeviceService);
  private readonly _fromUrl: WritableSignal<string> = signal("");
  public readonly fromTotem = computed(() => this.deviceService.isTotem());
  public readonly loading: WritableSignal<boolean> = signal(false);
  public readonly messages = UI_MESSAGES;
  public readonly loginForm: WritableSignal<FormGroup> = signal(new FormGroup({}));


  constructor() {
    this._activatedRoute.queryParams.subscribe(route => {
      this._fromUrl.set(route['fromUrl'] ?? '');
    });
  }

  private _handleLoginSuccess(): void {
    this._authService.loadUserData().then((user: User) => {
      this._authService.setLoggedUser(user);
      if (this.fromTotem()) {
        sessionStorage.setItem('loginOrigin', 'totem');
      }
      let url: string = "change-over-control";
      if (this._fromUrl() !== "") url = this._fromUrl();

      this._router.navigate([url]);
    }).catch(error => {
      this.handleSubmitError(error);
    }).finally(() => {
      this.loading.set(false);
    });
  }

  public onSubmit(): void {
    if (this.loginForm().invalid) {
      return;
    }
    this.loading.set(true);

    const credentials: AuthCredentials = {
      username: this.loginForm().value.registration ?? '',
      password: this.loginForm().value.password ?? ''
    };

    this._authService.login(credentials)
      .then(() => {
        this._handleLoginSuccess();
      }).catch(error => {
      this.handleSubmitError(error);
      this.loading.set(false);
    });
  }


  private handleSubmitError(error: unknown): void {
    const statusCode = this.extractErrorStatusCode(error);
    const messageKeys: Partial<Record<number, string>> = {
      [HttpStatusCode.Unauthorized]: 'login.errors.invalidCredentials',
      [HttpStatusCode.Forbidden]: 'login.errors.accountBlocked',
      [HttpStatusCode.BadRequest]: 'login.errors.systemError',
      [HttpStatusCode.InternalServerError]: 'login.errors.systemError',
      0: 'login.errors.connectionError',
    };

    const messageKey = (statusCode !== null ? messageKeys[statusCode] : null) ?? 'login.errors.unexpectedError';
    const translatedMessage = this.langService.instant(messageKey);
    this.notificationService.showError(translatedMessage);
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
