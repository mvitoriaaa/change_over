import {Component, computed, input, InputSignal, Signal} from '@angular/core';

@Component({
  selector: 'app-custom-progress-bar',
  imports: [],
  templateUrl: './custom-progress-bar.html',
  styleUrl: './custom-progress-bar.scss',
})
export class CustomProgressBar {
  public readonly width: InputSignal<number> = input(0);
  public readonly value: InputSignal<number> = input(0);
  public readonly class: InputSignal<string> = input("");
  public readonly valueColor: InputSignal<string> = input("var(--co-text-highlight)");

  protected readonly pxWidth: Signal<string> = computed(() => {
    return `${this.width()}px`;
  });

  protected readonly realValue: Signal<string> = computed(() => {
    if (this.value() > 100) return "100%";
    return `${this.value()}%`
  });
}
