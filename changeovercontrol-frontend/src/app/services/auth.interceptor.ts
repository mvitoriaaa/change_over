import {HttpErrorResponse, HttpInterceptorFn, HttpStatusCode} from '@angular/common/http';
import {inject} from '@angular/core';
import {AuthService} from './auth.service';
import {catchError} from 'rxjs/operators';
import {throwError} from 'rxjs';
import {NotificationService} from './notification-service';
import {ActivatedRoute} from '@angular/router';


export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService: AuthService = inject(AuthService);
  const notificationService: NotificationService = inject(NotificationService);
  const authToken: string | null = authService.getToken();
  const route: ActivatedRoute = inject(ActivatedRoute);
  const url: string = (route.snapshot as any)._routerState.url;

  const dupReq = authToken
    ? req.clone({
      headers: req.headers.set("Authorization", `Bearer ${authToken}`),
    })
    : req;

  const errMsg = authService.isAuthenticated()
     ? "Sessão expirada! Faça login novamente."
     : "Faça login para acessar as funcionalidades do sistema.";

  return next(dupReq).pipe(
    catchError((error: HttpErrorResponse) => {
      switch (error.status) {
        case HttpStatusCode.Unauthorized:
          if (authToken !== null && !authService.sessionExpiredNotified) {
            authService.sessionExpiredNotified = true;
            notificationService.showError(errMsg);
          }
           if (!url.includes("login") && !url.startsWith("/totem")) authService.logout(url);
          break;
        default:
          break;
      }

      // TODO: verify others global errors

      return throwError(() => error);
    })
  );
};
