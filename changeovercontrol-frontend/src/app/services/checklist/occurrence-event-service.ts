import {Injectable} from '@angular/core';
import {Subject} from 'rxjs';

@Injectable({
  providedIn: 'root',
})
export class OccurrenceEventService {
  private readonly _occurrenceCreated = new Subject<void>();

  readonly occurrenceCreated$ = this._occurrenceCreated.asObservable();

  emit(): void {
    this._occurrenceCreated.next();
  }
}
