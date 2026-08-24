import {Component, ElementRef, HostListener, inject, input, OnDestroy, output} from '@angular/core';
import {MatDivider} from '@angular/material/divider';
import {MatIcon} from '@angular/material/icon';
import {AuthService} from '../../services/auth.service';
import {MatDialog} from '@angular/material/dialog';
import {Dialog} from '../../shared/components/dialog/dialog';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {Subscription} from 'rxjs';


@Component({
  selector: 'app-profile-card',
  imports: [
    MatDivider,
    MatIcon,
    TranslatePipe,
  ],
  templateUrl: './profile-card.html',
  styleUrls: ['./profile-card.scss']
})
export class ProfileCard implements OnDestroy {

  userInitials = input.required<string>();
  isOpen = input<boolean>(false);
  userName = input.required<string>();

  onCloseMenu = output<void>();

  private authService = inject(AuthService);
  private translate = inject(TranslateService);
  readonly dialog = inject(MatDialog);

  readonly userRegistration: string;
  readonly userEmailHtml: string;
  userDepartments: string = '-';
  userRoleNames: string = '-';

  private readonly roleInternalValues: string[];
  private readonly departmentKeys: string[];
  private langSub: Subscription = Subscription.EMPTY;

  constructor(private elementRef: ElementRef) {
    const user = this.authService.getLoggedUser();

    this.userRegistration = user?.registrationNumber ?? '-';
    const email = user?.corporateEmail ?? '-';
    this.userEmailHtml = email === '-' ? '-'
      : email.length > 28
        ? email.replace(/(.{22})/g, '$1<br>')
        : email;
    this.roleInternalValues = [...new Set((user?.roles ?? []).map(r => r.internalValue))];
    this.departmentKeys = (user?.departments ?? []).map(d => d.name);

    this.userRoleNames = this.buildRoleNames();
    this.userDepartments = this.buildDepartmentNames();
    this.langSub = this.translate.onLangChange.subscribe(() => {
      this.userRoleNames = this.buildRoleNames();
      this.userDepartments = this.buildDepartmentNames();
    });
  }

  private buildRoleNames(): string {
    const names = this.roleInternalValues.map(v => this.translate.instant('roles.' + v));
    const chunks: string[] = [];
    for (let i = 0; i < names.length; i += 3) {
      chunks.push(names.slice(i, i + 3).join(', '));
    }
    return chunks.join('\n') || '-';
  }

  private buildDepartmentNames(): string {
    return this.departmentKeys.map(k => this.translate.instant('departments.' + k)).join(', ') || '-';
  }

  ngOnDestroy(): void {
    this.langSub.unsubscribe();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: Event): void {
    if (this.isOpen() && !this.elementRef.nativeElement.contains(event.target as Node)) {
      this.onCloseMenu.emit();
    }
  }

  @HostListener('click', ['$event'])
  onMenuClick(event: Event): void {
    event.stopPropagation();
  }

  onLogout(): void {
    this.onCloseMenu.emit();
    this.authService.logout();
  }

  openDialog(): void {
    const dialogRef = this.dialog.open(Dialog);

    dialogRef.afterClosed().subscribe(result => {
      if (result === true) {
        this.onLogout();
      }
    });
  }

}
