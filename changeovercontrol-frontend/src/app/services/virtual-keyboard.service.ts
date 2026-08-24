import {inject, Injectable, NgZone, signal} from '@angular/core';
import {NavigationEnd, Router} from '@angular/router';
import {filter} from 'rxjs/operators';

@Injectable({ providedIn: 'root' })
export class VirtualKeyboardService {
  private readonly router = inject(Router);
  private readonly ngZone = inject(NgZone);

  readonly isVisible = signal(false);
  readonly activeElement = signal<HTMLInputElement | HTMLTextAreaElement | null>(null);

  private _isTotemRoute = false;
  private hideTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    this._isTotemRoute = this.checkTotemUrl(this.router.url);

    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd)
    ).subscribe((e: NavigationEnd) => {
      this._isTotemRoute = this.checkTotemUrl(e.url);
      if (!this._isTotemRoute) this.forceHide();
    });
  }

  private checkTotemUrl(url: string): boolean {
    return url.startsWith('/totem');
  }

  get isOnTotemRoute(): boolean {
    return this._isTotemRoute;
  }

  show(element: HTMLInputElement | HTMLTextAreaElement): void {
    if (this.hideTimeout) {
      clearTimeout(this.hideTimeout);
      this.hideTimeout = null;
    }
    this.ngZone.run(() => {
      this.activeElement.set(element);
      this.isVisible.set(true);
    });
  }

  hide(): void {
    this.hideTimeout = setTimeout(() => {
      this.ngZone.run(() => {
        this.isVisible.set(false);
        this.activeElement.set(null);
      });
      this.hideTimeout = null;
    }, 250);
  }

  cancelHide(): void {
    if (this.hideTimeout) {
      clearTimeout(this.hideTimeout);
      this.hideTimeout = null;
    }
  }

  forceHide(): void {
    if (this.hideTimeout) {
      clearTimeout(this.hideTimeout);
      this.hideTimeout = null;
    }
    this.ngZone.run(() => {
      this.isVisible.set(false);
      this.activeElement.set(null);
    });
  }

  typeKey(key: string): void {
    const el = this.activeElement();
    if (!el) return;

    const start = el.selectionStart ?? el.value.length;
    const end = el.selectionEnd ?? el.value.length;

    if (key === '{bksp}') {
      if (start !== end) {
        el.value = el.value.slice(0, start) + el.value.slice(end);
        el.setSelectionRange(start, start);
      } else if (start > 0) {
        el.value = el.value.slice(0, start - 1) + el.value.slice(end);
        el.setSelectionRange(start - 1, start - 1);
      }
    } else if (key === '{space}') {
      el.value = el.value.slice(0, start) + ' ' + el.value.slice(end);
      el.setSelectionRange(start + 1, start + 1);
    } else if (key === '{enter}') {
      if (el.tagName.toLowerCase() === 'textarea') {
        el.value = el.value.slice(0, start) + '\n' + el.value.slice(end);
        el.setSelectionRange(start + 1, start + 1);
      }
    } else {
      el.value = el.value.slice(0, start) + key + el.value.slice(end);
      el.setSelectionRange(start + key.length, start + key.length);
    }

    el.dispatchEvent(new Event('input', { bubbles: true }));
  }
}
