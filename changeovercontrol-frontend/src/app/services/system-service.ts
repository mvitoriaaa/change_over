import {inject, Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface SystemModule {
  id: number;
  name: string;
  internalValue: string;
}

export interface SystemRole {
  roleId: number;
  displayName: string;
  internalValue: string;
  permissions: {
    permissionId: string;
    description: string;
  }[];
  module: SystemModule | null;
}

@Injectable({
  providedIn: 'root',
})
export class SystemService {
  private readonly http = inject(HttpClient);
  private readonly API_URL = environment.apiUrl;

  getAllModules(): Observable<SystemModule[]> {
    return this.http.get<SystemModule[]>(`${this.API_URL}/modules`);
  }

  getAllRoles(): Observable<SystemRole[]> {
    return this.http.get<SystemRole[]>(`${this.API_URL}/roles`);
  }
}
