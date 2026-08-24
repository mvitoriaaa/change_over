import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface UserRegistrationSearchResult {
  register: string;
  name: string;
  departmentId: number;
  departmentName: string;
  corporatePhone: string;
  corporateEmail: string;
}

@Injectable({
  providedIn: 'root',
})
export class UserRegistrationService {
  private readonly http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/user-registration`;

  searchByRegister(register: string): Observable<UserRegistrationSearchResult> {
    const params = new HttpParams().set('register', register);
    return this.http.get<UserRegistrationSearchResult>(`${this.API_URL}/search`, {params});
  }
}

