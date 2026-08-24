import {Injectable} from '@angular/core';
import {BehaviorSubject, Observable} from 'rxjs';

@Injectable({
  providedIn: 'root',
})
export class NeedUpdateService {
  private readonly _updateView: BehaviorSubject<string> = new BehaviorSubject("");

  constructor() {
    this._updateView.subscribe({
      next: (val: string) => {
      }
    })
  }

  get subject(): BehaviorSubject<string> {
    return this._updateView;
  }

  get updateView(): Observable<string> {
    return this._updateView.asObservable();
  }
}
