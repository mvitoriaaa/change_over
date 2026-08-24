import {computed, Injectable, OnDestroy, Signal, signal} from '@angular/core';

@Injectable()
export class ChecklistTimeService implements OnDestroy {

  private readonly _startMs = signal<number>(0);
  private readonly _nowMs = signal<number>(Date.now());
  private _intervalId: ReturnType<typeof setInterval> | null = null;

  readonly elapsedSeconds: Signal<number> = computed(() => {
    const diff = this._nowMs() - this._startMs();
    return diff > 0 ? Math.floor(diff / 1000) : 0;
  });

  readonly elapsedForGauge: Signal<string> = computed(() => {
    const total = this.elapsedSeconds();
    const h = Math.floor(total / 3600);
    const m = Math.floor((total % 3600) / 60);
    return `${h}h ${m}min`;
  });

  start(startTime: string): void {
    this.stop();
    this._startMs.set(new Date(startTime).getTime());
    this._nowMs.set(Date.now());

    this._intervalId = setInterval(() => {
      this._nowMs.set(Date.now());
    }, 1000);
  }

  stop(): void {
    if (this._intervalId !== null) {
      clearInterval(this._intervalId);
      this._intervalId = null;
    }
  }

  parseEstimatedTimeToSeconds(
    time: string
  ): number {

    if (!time) {
      return 0;
    }

    const normalized = time
      .replace('min', '')
      .replace(/\s+/g, '');

    const [hours, minutes] =
      normalized.split('h');

    return (
      Number(hours || 0) * 3600 +
      Number(minutes || 0) * 60
    );

  }

  parseSecondsToEstimatedTime(seconds: number): string {

    const totalMinutes = Math.ceil(seconds / 60);

    const hours = Math.floor(totalMinutes / 60);
    const minutes = totalMinutes % 60;

    return `${hours}h ${minutes.toString().padStart(2, '0')}min`;
  }

  ngOnDestroy(): void {
    this.stop();
  }
}
