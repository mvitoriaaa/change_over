import {computed, inject, Injectable, OnDestroy} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';
import {BehaviorSubject} from 'rxjs';
import {toSignal} from '@angular/core/rxjs-interop';
import {UserService} from './user-service';
import {AuthService} from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class LangService implements OnDestroy{
  private translate = inject(TranslateService);
  private _userService: UserService = inject(UserService);
  private _authService: AuthService = inject(AuthService);

  private _currentLanguage = new BehaviorSubject<string>('pt');
  public language$ = this._currentLanguage.asObservable();
  private _destroy$ = new BehaviorSubject<void>(undefined);
  readonly currentLanguage = toSignal(this._currentLanguage, { initialValue: 'pt' as const });

  readonly locale = computed(() =>
    this.currentLanguage() === 'pt' ? 'pt-BR' : 'en'
  );

  readonly dateFormat = computed(() =>
    this.currentLanguage() === 'pt' ? 'dd/MM/yyyy' : 'MM/dd/yyyy'
  );

  constructor() {
    this.translate.use('pt');
    this._currentLanguage.subscribe(lang => this.translate.use(lang));
  }

  public ngOnDestroy(): void {
    this._destroy$.next();
    this._destroy$.complete();
  }

  toggleLanguage(): void {
    const newLang = this.currentLanguage() === 'pt' ? 'en' : 'pt';
    if (this._authService.isAuthenticated()) {
      this._userService.updateSelfLang(
        {
          lang: newLang === 'pt' ? 'pt-BR' : 'en'
        }
      ).subscribe({next:() => {}});
    }
    this.setLanguage(newLang);
  }
    setLanguage(lang: 'pt' | 'en'): void {
    this._currentLanguage.next(lang);
    localStorage.setItem('selectedLanguage', lang);
  }
    loadSavedLanguage(): void {
    const savedLang = localStorage.getItem('selectedLanguage') as 'pt' | 'en';
    if (savedLang && ['pt', 'en'].includes(savedLang)) {
      this.setLanguage(savedLang);
    }
  }
  instant(key: string, interpolateParams?: object): string {
    return this.translate.instant(key, interpolateParams);
  }

  getLanguageButtonText(): string {
    return this.currentLanguage() === 'pt' ? 'PT-BR' : 'EN-US';
  }
}
