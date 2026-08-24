import {inject, Injectable, signal, WritableSignal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {lastValueFrom, tap} from 'rxjs';
import {environment} from '../../environments/environment.development';
import {Router} from '@angular/router';
import {User} from './user-service';
import {MatDialog} from '@angular/material/dialog';

export interface AuthCredentials {
  username: string;
  password?: string;
}

export interface AuthResponse {
  token: string;
  name: string;
  roles: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private dialog = inject(MatDialog);
  private apiUrl = environment.apiUrl;
  private readonly tokenKey = 'authToken';
  private readonly nameKey = 'authName';
  private readonly idKey = 'authId';
  private readonly roleKey = 'authRole';
  private readonly userDataKey = 'userData';
  private readonly emailKey = 'authEmail';

  public isAuthenticated = signal<boolean>(this.hasToken());
  public sessionExpiredNotified = false;
  private readonly _loggedUser: WritableSignal<User | null> = signal<User | null>(this.parseLoggedUser());

  // login(credentials: AuthCredentials): Observable<AuthResponse> {
  //   const url = `${this.apiUrl}/auth/login`;
  //   return this.http.post<AuthResponse>(url, credentials).pipe(
  //     tap(response => {
  //       if (response && response.token) {
  //         localStorage.setItem(this.tokenKey, response.token);
  //         localStorage.setItem(this.nameKey, response.name);
  //         localStorage.setItem(this.roleKey, response.roles);
  //         this.isAuthenticated.set(true);
  //       }
  //     })
  //   );
  // }

  login(credentials: AuthCredentials): Promise<AuthResponse> {
    const url = `${this.apiUrl}/auth/login`;

    return lastValueFrom(
      this.http.post<AuthResponse>(url, credentials).pipe(
        tap(response => {
          if (response && response.token) {
            localStorage.setItem(this.tokenKey, response.token);
            localStorage.setItem(this.nameKey, response.name);
            localStorage.setItem(this.roleKey, response.roles);
            localStorage.setItem(this.idKey, credentials.username);
            this.isAuthenticated.set(true);
            this.sessionExpiredNotified = false;

          }
        })
      )
    );
  }

  public loadUserData(): Promise<User> {
    const url = `${this.apiUrl}/users/self`;
    return lastValueFrom(this.http.get<User>(url));
  }

  public setLoggedUser(user: User): void {
    localStorage.setItem(this.userDataKey, JSON.stringify(user));
    this._loggedUser.set(user);
  }

  public getLoggedUser(): User {
    return (this._loggedUser() ?? {}) as User;
  }

  private parseLoggedUser(): User | null {
    const userData = localStorage.getItem(this.userDataKey);
    return userData ? JSON.parse(userData) : null;
  }

  getUserId(): string {
    const id = localStorage.getItem(this.idKey);
    return id || '0';
  }

  getUserName(): string {
    const name = localStorage.getItem(this.nameKey);
    return name || 'Usuário';
  }

  getUserEmail(): string {

    // console.log("loggeduser",this.getLoggedUser() )
    return this.getLoggedUser()?.corporateEmail ?? '';
  }

  private clearSession(): void {
    this.dialog.closeAll();
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.nameKey);
    localStorage.removeItem(this.roleKey);
    localStorage.removeItem(this.userDataKey);
    this._loggedUser.set(null);
    this.isAuthenticated.set(false);
    sessionStorage.removeItem('loginOrigin');
  }

  logout(fromUrl?: string, navigate = true): void {
    const loginOrigin = sessionStorage.getItem('loginOrigin');
    this.clearSession();

    if (!navigate) return;

    if (loginOrigin === 'totem') {
      this.router.navigate(['/totem']);
    } else {
      this.router.navigate(['/login'], {
        queryParams: fromUrl ? { fromUrl: fromUrl } : {}
      });
    }
  }

  definePassword(token: string, password: string): Promise<void> {
    const url = `${this.apiUrl}/auth/password/define`;
    return lastValueFrom(
      this.http.post<void>(url, { token, password })
    );
  }

  forgotPassword(registrationNumber: string): Promise<void> {
    const url = `${this.apiUrl}/auth/password/forgot`;
    return lastValueFrom(
      this.http.post<void>(url, { registrationNumber })
    );
  }

  getToken(): string | null {
    return localStorage.getItem(this.tokenKey);
  }

  private hasToken(): boolean {
    return !!localStorage.getItem(this.tokenKey);
  }


  isOperator(): boolean {
    const roles = this.getLoggedUser()?.userRoles ?? [];
    return roles.some(role => role.startsWith('OPERATOR'));
  }

  hasChecklistOperator(): boolean {
    const roles = this.getLoggedUser()?.userRoles ?? [];
    return roles.includes('OPERATOR_CHECKLIST_OPERATOR');
  }

  hasRole(...requiredRoles: string[]): boolean {

    const roles = this.getLoggedUser()?.userRoles ?? [];

    return requiredRoles.some(role =>
      roles.includes(role)
    );

  }


}
