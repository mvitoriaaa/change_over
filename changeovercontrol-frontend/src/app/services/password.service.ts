import {inject, Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

@Injectable({providedIn: 'root'})
export class PasswordService {
  private readonly http = inject(HttpClient);
  private readonly API = `${environment.apiUrl}/auth/password`;

  definePassword(token: string, password: string): Observable<void> {
    return this.http.post<void>(`${this.API}/define`, {token, password});
  }

  forgotPassword(registrationNumber: string): Observable<void> {
    return this.http.post<void>(`${this.API}/forgot`, {registrationNumber});
  }
}
