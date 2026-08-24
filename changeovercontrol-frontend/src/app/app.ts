import {Component, computed, inject, signal} from '@angular/core';
import {RouterOutlet} from '@angular/router';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MatSidenavModule} from '@angular/material/sidenav';
import {MatBadgeModule} from '@angular/material/badge';
import {MatTooltipModule} from '@angular/material/tooltip';
import {TranslateService} from "@ngx-translate/core";
import {AppToastContainerComponent} from './shared/components/app-toast/app-toast-container';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    RouterOutlet,
    MatButtonModule,
    MatIconModule,
    MatSidenavModule,
    MatBadgeModule,
    MatTooltipModule,
    AppToastContainerComponent,

  ],
  templateUrl: './app.html',
  styleUrls: ['./app.scss'],

})
export class App {
  private translate = inject(TranslateService);
  protected title = 'Change Over Control';

  collapsed = signal(false);
  notificationCount = signal(3);
  currentLanguage = signal('pt');
  userName = signal('João Silva');

  sidenavWidth = computed(() =>
    this.collapsed() ? '65px' : '302px'
  );

  toggleButtonPosition = computed(() => {
    const width = this.collapsed() ? 65 : 302;
    return `${width}px`;
  });

  constructor() {
    this.translate.addLangs(['pt', 'en']);
    this.translate.setFallbackLang('en');
    this.translate.use('pt');
  }

  userInitials = computed(() => {
    const name = this.userName();
    const names = name.trim().split(' ');
    if (names.length === 1) {
      return names[0].charAt(0).toUpperCase();
    }
    return (
      names[0].charAt(0) + names[names.length - 1].charAt(0)
    ).toUpperCase();
  });

  onLanguageClick() {
    const newLang = this.currentLanguage() === 'pt' ? 'en' : 'pt';
    this.currentLanguage.set(newLang);
  }

  onProfileClick() {
  }
}
