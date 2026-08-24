import {inject} from '@angular/core';
import {CanActivateFn, Router, UrlTree} from '@angular/router';
import {AuthService} from './auth.service';
import {NotificationService} from './notification-service';
import {DeviceService} from './device/device.service';

interface HomeRoute {
  route: string;
  roles: string[];
}

const ORDERED_HOME_ROUTES: HomeRoute[] = [
  {
    route: 'dashboard',
    roles: [],
  },
  {
    route: 'checklist/operador',
    roles: [],
  },
];

function getFirstAccessibleRoute(
  userRoles: string[],
): string {
  const deviceService: DeviceService = inject(DeviceService);
  const isTablet = deviceService.isTablet(); // ✅ aqui só adicionamos isso

  const isChecklistOperator =
    userRoles.includes('OPERATOR_CHECKLIST_OPERATOR');

  if (isTablet && isChecklistOperator) {
    return ORDERED_HOME_ROUTES[1].route;
  }

  return ORDERED_HOME_ROUTES[0].route;
}

export const mainAuthGuard: CanActivateFn = (_route, state): boolean | UrlTree => {
  const authService: AuthService = inject(AuthService);
  const router: Router = inject(Router);


  if (!authService.isAuthenticated()) {
    authService.logout(state.url);
    return false;
  }

  const urlPath = state.url.split('?')[0];
  if (urlPath === '/change-over-control' || urlPath === '/change-over-control/') {
    const userRoles = authService.getLoggedUser()?.userRoles ?? [];
    const target = getFirstAccessibleRoute(userRoles );
    return router.createUrlTree(['/change-over-control', ...target.split('/')]);
  }

  return true;
};

export const loginAuthGuard: CanActivateFn = (_route, _state) => {
  const authService: AuthService = inject(AuthService);
  const router: Router = inject(Router);

  if (authService.isAuthenticated()) {
    router.navigate(['/change-over-control']);
    return false;
  }

  return true;
};

export const routeAuthGuard: CanActivateFn = (route, state) => {
  const authService: AuthService = inject(AuthService);
  const userRoles: string[] = authService.getLoggedUser()?.userRoles ?? [];
  if (userRoles.includes('ADMIN')) return true;

  const notificationService: NotificationService = inject(NotificationService);
  const deviceService: DeviceService = inject(DeviceService);
  const requiredRoles: string[] = route.data?.['roles'] ?? [];
  const canAccess = (requiredRoles.length === 0) || (requiredRoles.some(role => userRoles.includes(role)))
  const tabletOperator: boolean = route.data?.['tabletOperator'] ?? false;
  const tabletValidation: boolean = deviceService.isTablet()?tabletOperator:true;

  if (canAccess && tabletValidation) return true;

  notificationService.showWarning('Você não tem permissão para acessar esta página.');
  authService.logout();
  return false;
};

