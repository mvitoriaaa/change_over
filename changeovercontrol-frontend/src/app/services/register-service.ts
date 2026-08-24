import {Injectable, signal} from '@angular/core';
import {environment} from '../../environments/environment';
import {HttpClient} from '@angular/common/http';
import {finalize} from 'rxjs';
import {ResourceCategory} from '../shared/enums/resource-category';

export interface Resource {
  id: number;
  description: string;
  category: ResourceCategory;
}

export interface ResourceItem {
  id: number;
  resourceId: number;
  checklistItensId: number;
  quantity: number;
  description: string;
}

@Injectable({
  providedIn: 'root',
})
export class RegisterService {

  private readonly API_BASE_URL = `${environment.apiUrl}/checklist`;
  public readonly loading = signal(false);

  constructor(private http: HttpClient) {}

  registerSubItem(id: number, description: string) {
    const url = `${this.API_BASE_URL}/sub-itens`;
    const payload = { description, checklistItemId: id }; // Enviando a descrição no corpo da requisição
    this.loading.set(true);

    return this.http.post<{ id: number }>(url, payload, {
      headers: {
        'Content-Type': 'application/json',
      },
    }).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  getSubItemsById(id: number) {
    const url = `${this.API_BASE_URL}/sub-itens/${id}`;

    this.loading.set(true);

    return this.http.get<{ id: number; description: string }[]>(url).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  deleteSubItem(id_item: number, id_subitem: number) {
    const url = `${this.API_BASE_URL}/sub-itens/${id_item}/${id_subitem}`;

    this.loading.set(true);

    return this.http.delete(url).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  getResources() {
    const url = `${this.API_BASE_URL}/resource`;
    this.loading.set(true);
    return this.http.get<any[]>(url).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  createResource(description: string, category: ResourceCategory) {
    const url = `${this.API_BASE_URL}/resource`;
    const payload = { description, category };
    this.loading.set(true);
    return this.http.post<Resource>(
      url,
      payload,
      {
        headers: {
          'Content-Type': 'application/json',
        },
      }
    ).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  updateResource(id: number, description: string, category: ResourceCategory) {
    const url = `${environment.apiUrl}/register/resource/${id}`;
    const payload = { description, category };
    this.loading.set(true);
    return this.http.put<Resource>(url, payload, {
      headers: { 'Content-Type': 'application/json' },
    }).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  createResourceItem(resourceId: number, checklistItensId: number, quantity: number) {
    const url = `${this.API_BASE_URL}/resource/item`;
    const payload = { resourceId, checklistItensId, quantity };
    this.loading.set(true);
    return this.http.post<{ id: number; resourceId: number; checklistItensId: number; quantity: number }>(
      url,
      payload,
      {
        headers: {
          'Content-Type': 'application/json',
        },
      }
    ).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  deleteResource(resourceId: number) {
    const url = `${this.API_BASE_URL}/resource/${resourceId}`;
    this.loading.set(true);
    return this.http.delete<void>(url).pipe(
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  getResourceItemsByChecklistId(checklistItensId: number) {
    const url = `${this.API_BASE_URL}/resource-items/${checklistItensId}`;
    this.loading.set(true);
    return this.http.get<ResourceItem[]>(url).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  deleteChecklistResource(resourceItemId: number) {
    const url = `${this.API_BASE_URL}/resource-items/${resourceItemId}`;
    this.loading.set(true);

    return this.http.delete<void>(url).pipe(
      finalize(() => this.loading.set(false))
    );
  }

  registerRequirement(dependentChecklistItemId: number, requiredChecklistItemId: number) {
    const url = `${this.API_BASE_URL}/requirements/${dependentChecklistItemId}/${requiredChecklistItemId}`;
    this.loading.set(true);

    return this.http.post<void>(url, {}).pipe(
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  getRequirementsByItemId(idItem: number) {
    const url = `${this.API_BASE_URL}/requirements/itens/${idItem}`;
    this.loading.set(true);

    return this.http.get<{ idItem: number; requirements: { idItem: number; description: string }[] }>(url).pipe(
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

  deleteRequirement(dependentChecklistItemId: number, requiredChecklistItemId: number) {
    const url = `${this.API_BASE_URL}/requirements/${dependentChecklistItemId}/${requiredChecklistItemId}`;
    this.loading.set(true);

    return this.http.delete<void>(url).pipe(
      finalize(() => {
        this.loading.set(false);
      })
    );
  }

}
