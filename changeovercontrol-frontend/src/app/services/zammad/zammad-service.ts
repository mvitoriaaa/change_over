import {Injectable} from '@angular/core';
import {HttpBackend, HttpClient} from '@angular/common/http';
import {lastValueFrom} from 'rxjs';
import {environment} from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ZammadService {
  private apiUrl = environment.zammadUrl;

  /**
   * HttpClient SEM INTERCEPTORS
   */
  private http: HttpClient;

  constructor(private handler: HttpBackend) {
    this.http = new HttpClient(handler);
  }

  private readonly FINGERPRINT_KEY = 'zammad_fingerprint';

  private getFingerprint(): string {
    let fingerprint = localStorage.getItem(this.FINGERPRINT_KEY);

    if (!fingerprint) {
      fingerprint =
        crypto.randomUUID() +
        crypto.randomUUID() +
        Date.now();

      localStorage.setItem(this.FINGERPRINT_KEY, fingerprint);
    }

    return fingerprint;
  }

  async getFormToken(): Promise<string> {
    const response: any = await lastValueFrom(
      this.http.post(
        `${this.apiUrl}/api/v1/form_config`,
        {
          fingerprint: this.getFingerprint()
        }
      )
    );

    return response.token;
  }

  async createTicket(request: {
    name: string;
    email: string;
    title: string;
    body: string;
    attachment?: File | null;
    sistema_origem?: string;
  }): Promise<any> {

    const token = await this.getFormToken();

    const formData = new FormData();

    formData.append('fingerprint', this.getFingerprint());
    formData.append('token', token);
    formData.append('name', request.name);
    formData.append('email', request.email);
    formData.append('title', request.title);
    formData.append('body', request.body);
    formData.append(
      'sistema_origem',
      request.sistema_origem ?? 'ChangeOver'
    );

    if (request.attachment) {
      formData.append('file[]', request.attachment);
    }

    // console.log('PAYLOAD ZAMMAD', {
    //   fingerprint: this.getFingerprint(),
    //   token,
    //   name: request.name,
    //   email: request.email,
    //   title: request.title,
    //   body: request.body,
    //   sistema_origem: request.sistema_origem ?? 'ChangeOver',
    //   attachment: request.attachment?.name
    // });

    const response: any = await lastValueFrom(
      this.http.post(
        `${this.apiUrl}/api/v1/form_submit`,
        formData
      )
    );

    if (response?.errors) {
      throw response.errors;
    }

    return response;
  }
}
