import {Component, computed, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {AppCustomSidenavComponent} from "../../components/app-custom-sidenav/app-custom-sidenav.component";
import {MatButtonModule} from "@angular/material/button";
import {MatSidenavModule} from "@angular/material/sidenav";
import {MatToolbar} from "@angular/material/toolbar";
import {RouterOutlet} from "@angular/router";
import {MatIconModule} from '@angular/material/icon';
import {MatBadgeModule} from '@angular/material/badge';
import {MatTooltipModule} from '@angular/material/tooltip';
import {AuthService} from '../../services/auth.service';
import {ProfileCard} from '../../components/profile-card/profile-card';
import {WebsocketService} from '../../shared/websocket/services/websocket.service';
import {LangService} from '../../services/lang-service';
import {AppLanguageButton} from '../../components/app-language-button/app-language-button';
import {TranslatePipe} from '@ngx-translate/core';
import {NotificationBell} from '../../components/notification-bell/notification-bell';
import {DeviceService} from '../../services/device/device.service';
import {LayoutService} from '../../services/sidenav/sidenav.service';

@Component({
  selector: 'app-main',
  standalone: true,
  imports: [
    RouterOutlet,
    MatToolbar,
    MatButtonModule,
    MatIconModule,
    MatSidenavModule,
    MatBadgeModule,
    MatTooltipModule,
    AppCustomSidenavComponent,
    ProfileCard,
    AppLanguageButton,
    TranslatePipe,
    NotificationBell,
  ],
  templateUrl: './main.html',
  styleUrl: './main.scss'
})
export class Main implements OnDestroy, OnInit {
  private readonly compactMenuBreakpoint = 1366;
  private langService = inject(LangService);
  private _websocket: WebsocketService = inject(WebsocketService);
  protected title = 'Change Over Control';
  private authService = inject(AuthService);
  private deviceService = inject(DeviceService);
  isChecklistOperator = false ;
  isTablet = false;
  private layoutService = inject(LayoutService);

  constructor() {
    this._websocket.connect();
    this._websocket.canRetry.set(true);

    const userRoles: string[] = this.authService.getLoggedUser()?.userRoles ?? [];

    this.isChecklistOperator = userRoles.includes('OPERATOR_CHECKLIST_OPERATOR');
    this.isTablet = this.deviceService.isTablet();
  }

  collapsed = signal(window.innerWidth <= this.compactMenuBreakpoint);

  toggleMenu(): void {
    const collapsed = !this.collapsed();

    this.collapsed.set(collapsed);
    this.layoutService.menuCollapsed.set(collapsed);
  }


  userName = signal(this.authService.getUserName() || 'João Silva');

  isProfileDropdownOpen = signal(false);

  sidenavWidth = computed(() =>
    this.collapsed() ? '65px' : '302px'
  );

  toggleButtonPosition = computed(() => {
    const width = this.collapsed() ? 65 : 302;
    return `${width}px`;
  });

  onNotificationOpened(): void {
    if (this.deviceService.isTablet() && !this.collapsed()) {
      this.collapsed.set(true);
      this.layoutService.menuCollapsed.set(true);
    }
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

  private readonly onStorageChange = (event: StorageEvent): void => {
    if (event.storageArea === localStorage && event.key === 'passwordDefined' && event.newValue) {
      
      window.location.href = '/login';
    }
  };

  ngOnInit(): void {
    this.langService.loadSavedLanguage();
    window.addEventListener('storage', this.onStorageChange);
    localStorage.removeItem('passwordDefined');
  }

  public ngOnDestroy(): void {
    window.removeEventListener('storage', this.onStorageChange);
    this._websocket.canRetry.set(false);
    this._websocket.disconnect();
  }

  closeProfileMenu(): void {
    this.isProfileDropdownOpen.set(false);
  }

  onProfileClick() {
    this.isProfileDropdownOpen.update(value => !value);
  }
}
