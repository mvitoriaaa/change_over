import {ChangeDetectionStrategy, Component, computed, inject, OnDestroy, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormControl, ReactiveFormsModule} from '@angular/forms';
import {Router} from '@angular/router';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged, skip, Subject, takeUntil} from 'rxjs';
import {MatDialog} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatSlideToggleChange, MatSlideToggleModule} from '@angular/material/slide-toggle';
import {MatTooltipModule} from '@angular/material/tooltip';

import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppSearchbarComponent} from '../../../components/app-searchbar/app-searchbar.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {AppTableComponent, TableColumn, TableData} from '../../../components/app-table/app-table.component';
import {ActionButtons, CustomCell} from '../../../components/app-table/app-table-directives';
import {AppPapeisInfo} from '../../../components/app-papeis-info/app-papeis-info';
import {NotificationService} from '../../../services/notification-service';
import {Department, RoleResume, User, UserService} from '../../../services/user-service';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppModalConfirmation} from '../../../components/app-modal-confirmation/app-modal-confirmation';


@Component({
  selector: 'app-users-listagem',
  standalone: true,
  imports: [
    CommonModule,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppSearchbarComponent,
    AppButtonComponent,
    AppTableComponent,
    ActionButtons,
    CustomCell,
    GenericDropdownComponent,
    ReactiveFormsModule,
    MatIconModule,
    MatButtonModule,
    MatSlideToggleModule,
    MatTooltipModule,
    TranslatePipe,
  ],
  templateUrl: './listagem.html',
  styleUrl: './listagem.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class UsersListagem implements OnDestroy {
  private readonly userService = inject(UserService);
  private readonly router = inject(Router);
  private readonly toast = inject(NotificationService);
  private readonly dialog = inject(MatDialog);
  private readonly translate = inject(TranslateService);
  private readonly destroy$ = new Subject<void>();

  private readonly langTick = signal(0);

  openPapeisInfo(): void {
    this.dialog.open(AppPapeisInfo, {
      panelClass: 'filter-modal-container',
      hasBackdrop: true,
    });
  }

  breadcrumbs = computed<BreadcrumbItem[]>(() => {
    this.langTick();
    return [
      {label: this.translate.instant('users.listagem.breadcrumb.users')},
      {label: this.translate.instant('users.listagem.breadcrumb.listagem')},
    ];
  });

  isLoading = signal(false);
  pageIndex = signal(0);
  pageSize = signal(10);
  totalElements = signal(0);

  statusControl = new FormControl<string>('ALL');
  roleControl = new FormControl<number[]>([]);
  departmentControl = new FormControl<number[]>([]);

  users = signal<User[]>([]);
  private rawRoles = signal<RoleResume[]>([]);
  private rawDepartments = signal<Department[]>([]);

  roles = computed<RoleResume[]>(() => {
    this.langTick();
    return this.rawRoles().map(r => ({
      ...r,
      displayName: this.translate.instant('roles.' + r.internalValue),
    }));
  });

  departments = computed<Department[]>(() => {
    this.langTick();
    return this.rawDepartments().map(d => ({
      ...d,
      description: this.translate.instant('departments.' + d.name),
    }));
  });

  private readonly searchInput = signal('');
  readonly searchTerm = toSignal(
    toObservable(this.searchInput).pipe(debounceTime(700), distinctUntilChanged()),
    {initialValue: ''}
  );

  private readonly roleValue = toSignal(this.roleControl.valueChanges, {initialValue: this.roleControl.value ?? []});
  private readonly deptValue = toSignal(this.departmentControl.valueChanges, {initialValue: this.departmentControl.value ?? []});

  readonly textNotFoundMessage = computed(() => {
    this.langTick();
    return (!!this.searchTerm() || !!this.roleValue()?.length || !!this.deptValue()?.length)
      ? this.translate.instant('users.listagem.notFound')
      : this.translate.instant('users.listagem.searchOrFilter');
  });

  statusOptions = [
    {value: 'ALL', label: 'Todos'},
    {value: 'ACTIVE', label: 'Ativos'},
    {value: 'INACTIVE', label: 'Inativos'},
  ];

  columns = computed<TableColumn[]>(() => {
    this.langTick();
    return [
      {key: 'fullName', label: this.translate.instant('users.listagem.columns.fullName'), type: 'text'},
      {key: 'registrationNumber', label: this.translate.instant('users.listagem.columns.registrationNumber'), type: 'text'},
      {key: 'profileLabel', label: this.translate.instant('users.listagem.columns.profile'), type: 'text'},
      {key: 'departmentLabel', label: this.translate.instant('users.listagem.columns.department'), type: 'text'},
      {key: 'phoneLabel', label: this.translate.instant('users.listagem.columns.corporatePhone'), type: 'text'},
      {key: 'corporateEmail', label: this.translate.instant('users.listagem.columns.corporateEmail'), type: 'text'},
      {key: 'actions', label: this.translate.instant('users.listagem.columns.actions'), type: 'action'},
    ];
  });

  tableData = computed<TableData[]>(() => {
    this.langTick();
    return this.users().map(u => {
      const profileNames = [...new Map(
        (u.roles ?? []).map(r => [r.roleId, this.translate.instant('roles.' + r.internalValue)])
      ).values()];
      const departmentNames = (u.departments ?? []).map(d =>
        this.translate.instant('departments.' + d.name)
      );
      const formattedPhone = this.formatPhone(u.corporatePhoneNumber);
      return {...u, profileNames, departmentNames, formattedPhone};
    });
  });

  private formatPhone(phone: string | null | undefined): string {
    if (!phone) return '—';
    const digits = phone.replace(/\D/g, '');
    if (digits.length === 11) {
      return `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`;
    }
    if (digits.length === 10) {
      return `(${digits.slice(0, 2)}) ${digits.slice(2, 6)}-${digits.slice(6)}`;
    }
    return phone;
  }

  constructor() {
    this.translate.onLangChange.pipe(takeUntil(this.destroy$)).subscribe(() => {
      this.langTick.update(v => v + 1);
    });

    toObservable(this.searchTerm)
      .pipe(skip(1), takeUntil(this.destroy$))
      .subscribe(() => { this.pageIndex.set(0); this.loadUsers(); });

    this.roleControl.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => { this.pageIndex.set(0); this.loadUsers(); });

    this.departmentControl.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => { this.pageIndex.set(0); this.loadUsers(); });

    this.loadUsers();
    this.loadRoles();
    this.loadDepartments();
  }

  private loadUsers(): void {
    this.isLoading.set(true);
    const keyword = this.searchTerm() || undefined;
    const roleIds = this.roleControl.value?.length ? this.roleControl.value : undefined;
    const departmentIds = this.departmentControl.value?.length ? this.departmentControl.value : undefined;
    this.userService.getAllUsers(keyword, roleIds, departmentIds, this.pageIndex(), this.pageSize())
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page) => {
          this.users.set(page.content);
          this.totalElements.set(page.totalElements);
          this.isLoading.set(false);
        },
        error: () => {
          this.toast.showError(this.translate.instant('users.listagem.toast.errorLoad'));
          this.isLoading.set(false);
        },
      });
  }

  private loadRoles(): void {
    this.userService.getRoles().pipe(takeUntil(this.destroy$)).subscribe({
      next: (r) => this.rawRoles.set(r),
    });
  }

  private loadDepartments(): void {
    this.userService.getDepartmentsWithUsers().pipe(takeUntil(this.destroy$)).subscribe({
      next: (d) => this.rawDepartments.set(d),
    });
  }

  onSearchChange(value: string): void {
    this.searchInput.set(value);
  }

  onPageChange(e: any): void {
    this.pageIndex.set(e.pageIndex);
    this.pageSize.set(e.pageSize);
    this.loadUsers();
  }

  navigateToView(row: any): void {
    this.router.navigate(['/change-over-control/users/view', row.registrationNumber]);
  }

  navigateToEdit(row: any): void {
    this.router.navigate(['/change-over-control/users/edit', row.registrationNumber]);
  }

  navigateToCadastro(): void {
    this.router.navigate(['/change-over-control/users/cadastro']);
  }

  resendRegistrationEmail(row: any): void {
    this.userService.sendRegistrationEmail(row.registrationNumber)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => this.toast.showSuccess(this.translate.instant('users.listagem.toast.linkSent')),
        error: () => this.toast.showError(this.translate.instant('users.listagem.toast.errorResendLink')),
      });
  }

  confirmToggleStatus(event: MatSlideToggleChange, row: any): void {
    const user = row as User;
    const isActive = user.status === 'ACTIVE';
    const newStatus = isActive ? 'INACTIVE' : 'ACTIVE';

    const dialogRef = this.dialog.open(AppModalConfirmation, {
      data: {
        title: isActive
          ? this.translate.instant('users.listagem.toggleModal.deactivateTitle')
          : this.translate.instant('users.listagem.toggleModal.activateTitle'),
        content: isActive
          ? this.translate.instant('users.listagem.toggleModal.deactivateContent')
          : this.translate.instant('users.listagem.toggleModal.activateContent'),
      }
    });

    dialogRef.afterClosed().subscribe((confirmed) => {
      if (!confirmed) {
        event.source.checked = isActive;
        return;
      }
      this.userService.updateStatus(user.registrationNumber, newStatus)
        .subscribe({
          next: () => {
            this.toast.showSuccess(isActive
              ? this.translate.instant('users.listagem.toast.deactivated')
              : this.translate.instant('users.listagem.toast.activated'));
            this.loadUsers();
          },
          error: () => {
            event.source.checked = isActive;
            this.toast.showError(this.translate.instant('users.listagem.toast.errorUpdateStatus'));
          }
        });
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}
