import {inject, Injectable} from '@angular/core';
import {HttpClient, HttpParams} from '@angular/common/http';
import {Observable} from 'rxjs';
import {environment} from '../../environments/environment';

export interface Department {
  id: number;
  name: string;
  description: string;
}

export interface Permission {
  permissionId: string;
  description: string;
}

export interface Module {
  id: number;
  name: string;
  internalValue: string;
  hasNotification: boolean;
  enabled: boolean;
  roleBlacklist: string[];
}

export interface Role {
  roleId: number;
  displayName: string;
  internalValue: string;
  permissions: Permission[];
  module: Module | null;
}

export interface RoleResume {
  roleId: number;
  displayName: string;
  internalValue: string;
  permissions: Permission[];
}

export interface User {
  fullName: string;
  corporatePhoneNumber: string;
  registrationNumber: string;
  corporateEmail: string;
  status: string;
  lastLoginAt: string | null;
  roles: Role[];
  userRoles: string[];
  departments: Department[];
  defaultLanguage: string;
  hasPassword: boolean;
}

export interface UserPage {
  content: User[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface UserRoleRequest {
  roleId: number;
  moduleId: number;
}

export interface CreateUserRequest {
  fullName: string;
  corporatePhoneNumber?: string;
  registrationNumber: string;
  corporateEmail: string;
  departmentIdList: number[];
  roles: UserRoleRequest[];
  defaultLanguage: string;
  notificationModuleIds?: number[];
}

@Injectable({
  providedIn: 'root',
})
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly API_URL = `${environment.apiUrl}/users`;
  private readonly ROLES_URL = `${environment.apiUrl}/roles`;
  private readonly MODULES_URL = `${environment.apiUrl}/modules`;

  searchUserByRegistration(registrationNumber: string): Observable<User> {
    return this.http.get<User>(`${this.API_URL}/${registrationNumber}`);
  }

  getUserById(registrationNumber: string): Observable<User> {
    return this.http.get<User>(`${this.API_URL}/${registrationNumber}`);
  }

  getAllUsers(keyword?: string, roleIds?: number[], departmentIds?: number[], page = 0, size = 10): Observable<UserPage> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    if (keyword) params = params.set('keyword', keyword);
    if (roleIds?.length) {
      roleIds.forEach(id => { params = params.append('roleid', id.toString()); });
    }
    if (departmentIds?.length) {
      departmentIds.forEach(id => { params = params.append('departmentid', id.toString()); });
    }
    return this.http.get<UserPage>(this.API_URL, {params});
  }

  createUser(request: CreateUserRequest): Observable<User> {
    return this.http.post<User>(this.API_URL, request);
  }

  updateUser(registrationNumber: string, request: Partial<CreateUserRequest>): Observable<User> {
    return this.http.put<User>(`${this.API_URL}/${registrationNumber}`, request);
  }

  public updateSelfLang(lang: {lang: string}): Observable<User> {
    return this.http.patch<User>(`${this.API_URL}/self`, lang);
  }

  updateStatus(registrationNumber: string, status: 'ACTIVE' | 'INACTIVE'): Observable<User> {
    return this.http.patch<User>(`${this.API_URL}/${registrationNumber}/status`, {status});
  }

  getDepartmentsWithUsers(): Observable<Department[]> {
    return this.http.get<Department[]>(`${this.API_URL}/departments`);
  }

  public getDepartments(): Observable<Department[]> {
    return this.http.get<Department[]>(`${environment.apiUrl}/checklist/departments`);
  }

  getRoles(): Observable<RoleResume[]> {
    return this.http.get<RoleResume[]>(this.ROLES_URL);
  }

  getModules(): Observable<Module[]> {
    return this.http.get<Module[]>(this.MODULES_URL);
  }

  sendRegistrationEmail(registrationNumber: string): Observable<void> {
    return this.http.post<void>(`${this.API_URL}/${registrationNumber}/send-registration-email`, {});
  }

  getUserNotificationModules(registrationNumber: string): Observable<number[]> {
    return this.http.get<number[]>(`${this.API_URL}/${registrationNumber}/notification-modules`);
  }
}
