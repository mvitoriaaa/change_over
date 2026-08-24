import {Component, input} from '@angular/core';

@Component({
  selector: 'app-subtitle-filter',
  imports: [],
  template: `
    <div class="subtitle-container">
      <h2 class="subtitle">
        {{ subtitle() }}</h2>
      <div class="line"></div>
    </div>
  `,
  standalone: true,
  styleUrl: './app-subtitle-filter.scss'
})
export class AppSubtitleFilter {

  subtitle = input<string>('Subtítulo padrão');

}
