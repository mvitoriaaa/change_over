import {Component, input} from '@angular/core';
import {CommonModule} from '@angular/common';

@Component({
  selector: 'app-title',
  standalone: true,
  imports: [CommonModule],
  template: `
    <h2>{{ title() }}</h2>

  `,
  styleUrl: './app-title.component.scss'
})
export class AppTitleComponent {
  title = input('fdsfds');
}
