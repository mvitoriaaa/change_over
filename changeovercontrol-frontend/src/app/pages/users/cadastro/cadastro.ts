import {ChangeDetectionStrategy, Component, computed, inject, OnDestroy, OnInit, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {forkJoin, Subject, takeUntil} from 'rxjs';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatCheckboxModule} from '@angular/material/checkbox';
import {MatDialog} from '@angular/material/dialog';

import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {AppPanelTitle} from '../../../shared/components/app-panel-title/app-panel-title';
import {AppModalConfirmation} from '../../../components/app-modal-confirmation/app-modal-confirmation';
import {NotificationService} from '../../../services/notification-service';
import {
  CreateUserRequest,
  Department,
  Module,
  Role,
  RoleResume,
  User,
  UserService
} from '../../../services/user-service';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {foxconnEmailValidator} from '../../../shared/validators/email.validators';
import {HttpErrorResponse} from '@angular/common/http';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

const ADMIN_ROLE_ID = 1;
const ADMIN_MODULE_ID = 20;
const HIDDEN_MODULE_INTERNAL_VALUES = ['FEEDER_LIST'];

interface ModulePermission {
  module: Module;
  selectedRoleId: number | null;
  notificationEnabled: boolean;
}

@Component({
  selector: 'app-users-cadastro',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatCheckboxModule,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    AppPanelTitle,
    GenericDropdownComponent,
    TranslatePipe,
  ],
  templateUrl: './cadastro.html',
  styleUrl: './cadastro.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class UsersCadastro implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly toast = inject(NotificationService);
  private readonly dialog = inject(MatDialog);
  private readonly translate = inject(TranslateService);
  private readonly destroy$ = new Subject<void>();
  private readonly langTick = signal(0);

  isLoading = signal(false);
  isAdmin = signal(false);
  isEditMode = signal(false);
  isViewMode = signal(false);
  editingRegistrationNumber = signal<string | null>(null);
  readonly hasChanges = signal(false);

  breadcrumbs = computed<BreadcrumbItem[]>(() => {
    this.langTick();
    const usersLabel = this.translate.instant('users.listagem.breadcrumb.users');
    if (this.isViewMode()) return [{label: usersLabel}, {label: this.translate.instant('users.cadastro.breadcrumb.view')}];
    if (this.isEditMode()) return [{label: usersLabel}, {label: this.translate.instant('users.cadastro.breadcrumb.edit')}];
    return [{label: usersLabel}, {label: this.translate.instant('users.cadastro.breadcrumb.registration')}];
  });

  private originalSnapshot: {
    formValue: any;
    isAdmin: boolean;
    modulePermissions: { moduleId: number; roleId: number | null; notificationEnabled: boolean }[];
  } | null = null;

  pageTitle = computed(() => {
    this.langTick();
    if (this.isViewMode()) return this.translate.instant('users.cadastro.pageTitle.view');
    if (this.isEditMode()) return this.translate.instant('users.cadastro.pageTitle.edit');
    return this.translate.instant('users.cadastro.pageTitle.registration');
  });

  departments = signal<Department[]>([]);
  roles = signal<RoleResume[]>([]);
  modules = signal<Module[]>([]);
  modulePermissions = signal<ModulePermission[]>([]);

  form!: FormGroup;

  constructor() {
    this.translate.onLangChange.pipe(takeUntil(this.destroy$)).subscribe(() => {
      this.langTick.update(v => v + 1);
    });
  }

  ngOnInit(): void {
    this.form = this.fb.group({
      fullName: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(30)]],
      registrationNumber: ['', [Validators.required, Validators.minLength(3), Validators.pattern(/^\d+$/)]],
      corporatePhoneNumber: ['', [Validators.minLength(14), Validators.maxLength(15)]],
      corporateEmail: ['', [Validators.email, Validators.required, foxconnEmailValidator()]],
      departmentIdList: [[], [Validators.required]],
    });

    const idParam = this.route.snapshot.paramMap.get('id');
    const urlSegment = this.route.snapshot.url[0]?.path;

    if (idParam) {
      const isView = urlSegment === 'view';
      this.isViewMode.set(isView);
      this.isEditMode.set(!isView);
      this.editingRegistrationNumber.set(idParam);
      this.form.get('registrationNumber')?.disable();
      this.loadForEdit(idParam);
    } else {
      this.loadDepartments();
      this.loadRoles();
      this.loadModules();
    }
  }

  private loadForEdit(registrationNumber: string): void {
    this.isLoading.set(true);
    forkJoin({
      user: this.userService.getUserById(registrationNumber),
      modules: this.userService.getModules(),
      roles: this.userService.getRoles(),
      departments: this.userService.getDepartments(),
      notificationModuleIds: this.userService.getUserNotificationModules(registrationNumber),
    }).pipe(takeUntil(this.destroy$)).subscribe({
      next: ({user, modules, roles, departments, notificationModuleIds}) => {
        const filteredModules = modules.filter(m => m.id !== ADMIN_MODULE_ID && m.enabled && !HIDDEN_MODULE_INTERNAL_VALUES.includes(m.internalValue));
        this.modules.set(filteredModules);
        this.roles.set(roles);
        this.departments.set(departments);
        this.populateFormWithUser(user, filteredModules, new Set(notificationModuleIds));
        if (this.isViewMode()) {
          this.form.disable();
        } else {
          this.captureOriginalSnapshot();
          this.startChangeTracking();
        }
        this.isLoading.set(false);
      },
      error: () => {
        this.toast.showError(this.translate.instant('users.cadastro.toast.errorLoad'));
        this.isLoading.set(false);
      },
    });
  }

  private populateFormWithUser(user: User, modules: Module[], notificationModuleIds: Set<number> = new Set()): void {
    const isAdmin = user.roles.some((r: Role) => r.roleId === ADMIN_ROLE_ID);
    this.isAdmin.set(isAdmin);

    const phoneDigits = (user.corporatePhoneNumber ?? '').replace(/\D/g, '');

    this.form.patchValue({
      fullName: user.fullName,
      registrationNumber: user.registrationNumber,
      corporatePhoneNumber: phoneDigits ? this.applyPhoneMaskProgressive(phoneDigits) : '',
      corporateEmail: user.corporateEmail,
      departmentIdList: user.departments?.map((d: Department) => d.id) ?? [],
    });

    if (!isAdmin) {
      const roleByModuleId = new Map<number, number>();
      user.roles
        .filter((r: Role) => r.module != null)
        .forEach((r: Role) => roleByModuleId.set(r.module!.id, r.roleId));

      this.modulePermissions.set(
        modules.map(m => ({
          module: m,
          selectedRoleId: roleByModuleId.get(m.id) ?? null,
          notificationEnabled: notificationModuleIds.has(m.id),
        }))
      );
    }
  }

  private loadDepartments(): void {
    this.userService.getDepartments().pipe(takeUntil(this.destroy$)).subscribe({
      next: (d) => this.departments.set(d),
      error: () => this.toast.showError(this.translate.instant('users.cadastro.toast.errorLoadDepts')),
    });
  }

  private loadRoles(): void {
    this.userService.getRoles().pipe(takeUntil(this.destroy$)).subscribe({
      next: (r) => this.roles.set(r),
    });
  }

  private loadModules(): void {
    this.userService.getModules().pipe(takeUntil(this.destroy$)).subscribe({
      next: (mods) => {
        const filtered = mods.filter(m => m.id !== ADMIN_MODULE_ID && m.enabled && !HIDDEN_MODULE_INTERNAL_VALUES.includes(m.internalValue));
        this.modules.set(filtered);
        this.modulePermissions.set(filtered.map(m => ({module: m, selectedRoleId: null, notificationEnabled: false})));
      },
    });
  }

  onPhoneInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const digits = input.value.replace(/\D/g, '').slice(0, 11);
    const masked = this.applyPhoneMaskProgressive(digits);
    this.form.get('corporatePhoneNumber')!.setValue(masked, {emitEvent: false});
    input.value = masked;
    this.checkForChanges();
  }

  onEmailBlur(): void {
    const ctrl = this.form.get('corporateEmail')!;
    if (ctrl.value && ctrl.hasError('foxconnDomain')) {
      this.toast.showError(this.translate.instant('users.cadastro.toast.invalidEmail'));
    }
  }

  private applyPhoneMaskProgressive(digits: string): string {
    if (!digits) return '';
    if (digits.length <= 2) return `(${digits}`;
    if (digits.length <= 6) return `(${digits.slice(0, 2)}) ${digits.slice(2)}`;
    const bodyDigits = digits.slice(2);
    if (digits.length <= 10) {
      if (bodyDigits.length <= 4) return `(${digits.slice(0, 2)}) ${bodyDigits}`;
      return `(${digits.slice(0, 2)}) ${bodyDigits.slice(0, 4)}-${bodyDigits.slice(4)}`;
    }
    return `(${digits.slice(0, 2)}) ${bodyDigits.slice(0, 5)}-${bodyDigits.slice(5)}`;
  }

  onAdminChange(checked: boolean): void {
    this.isAdmin.set(checked);
    if (checked) {
      this.modulePermissions.update(perms => perms.map(p => ({...p, selectedRoleId: null})));
    } else if (this.modulePermissions().length === 0) {
      this.modulePermissions.set(
        this.modules().map(m => ({module: m, selectedRoleId: null, notificationEnabled: false}))
      );
    }
    this.checkForChanges();
  }

  setModuleRole(moduleId: number, roleId: number | null): void {
    this.modulePermissions.update(perms =>
      perms.map(p => p.module.id === moduleId ? {...p, selectedRoleId: roleId} : p)
    );
    this.checkForChanges();
  }

  toggleNotification(moduleId: number, enabled: boolean): void {
    this.modulePermissions.update(perms =>
      perms.map(p => p.module.id === moduleId ? {...p, notificationEnabled: enabled} : p)
    );
    this.checkForChanges();
  }

  getRoleForModule(moduleId: number): number | null {
    return this.modulePermissions().find(p => p.module.id === moduleId)?.selectedRoleId ?? null;
  }

  private captureOriginalSnapshot(): void {
    const formValue = this.form.getRawValue();
    this.originalSnapshot = {
      formValue: {
        ...formValue,
        departmentIdList: [...(formValue.departmentIdList ?? [])].sort(),
      },
      isAdmin: this.isAdmin(),
      modulePermissions: this.modulePermissions().map(p => ({
        moduleId: p.module.id,
        roleId: p.selectedRoleId,
        notificationEnabled: p.notificationEnabled,
      })),
    };
  }

  private startChangeTracking(): void {
    this.form.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => this.checkForChanges());
  }

  private checkForChanges(): void {
    if (!this.originalSnapshot) return;

    const currentFormValue = this.form.getRawValue();
    const normalizedCurrent = {
      ...currentFormValue,
      departmentIdList: [...(currentFormValue.departmentIdList ?? [])].sort(),
    };

    const formChanged = JSON.stringify(normalizedCurrent) !== JSON.stringify(this.originalSnapshot.formValue);
    const adminChanged = this.isAdmin() !== this.originalSnapshot.isAdmin;
    const currentPerms = JSON.stringify(
      this.modulePermissions().map(p => ({ moduleId: p.module.id, roleId: p.selectedRoleId, notificationEnabled: p.notificationEnabled }))
    );
    const originalPerms = JSON.stringify(this.originalSnapshot.modulePermissions);
    const permsChanged = currentPerms !== originalPerms;

    this.hasChanges.set(formChanged || adminChanged || permsChanged);
  }

  canSave(): boolean {
    if (this.form.invalid) return false;
    if (this.isEditMode() && !this.hasChanges()) return false;
    if (this.isAdmin()) return true;
    return this.modulePermissions().some(p => p.selectedRoleId != null);
  }

  onSave(): void {
    if (!this.canSave()) {
      this.form.markAllAsTouched();
      return;
    }

    const val = this.form.getRawValue();
    let roles: {roleId: number; moduleId: number}[] = [];

    if (this.isAdmin()) {
      roles = [{roleId: ADMIN_ROLE_ID, moduleId: ADMIN_MODULE_ID}];
    } else {
      roles = this.modulePermissions()
        .filter(p => p.selectedRoleId != null)
        .map(p => ({roleId: p.selectedRoleId!, moduleId: p.module.id}));
    }

    const notificationModuleIds = this.isAdmin()
      ? []
      : this.modulePermissions().filter(p => p.notificationEnabled).map(p => p.module.id);

    const payload: Partial<CreateUserRequest> = {
      fullName: val.fullName,
      corporateEmail: val.corporateEmail,
      departmentIdList: val.departmentIdList ?? [],
      roles,
      defaultLanguage: 'pt-BR',
      notificationModuleIds,
    };

    if (val.corporatePhoneNumber) {
      payload.corporatePhoneNumber = val.corporatePhoneNumber.replace(/\D/g, '');
    }

    this.isLoading.set(true);

    if (this.isEditMode()) {
      this.userService.updateUser(this.editingRegistrationNumber()!, payload)
        .pipe(takeUntil(this.destroy$))
        .subscribe({
          next: () => {
            this.isLoading.set(false);
            this.toast.showSuccess(this.translate.instant('users.cadastro.toast.saved'));
            this.router.navigate(['/change-over-control/users/listagem']);
          },
          error: (err: HttpErrorResponse) => {
            this.isLoading.set(false);
            this.toast.showError(err.error?.message || this.translate.instant('users.cadastro.toast.errorUpdate'));
          },
        });
    } else {
      payload.registrationNumber = val.registrationNumber;
      this.userService.createUser(payload as CreateUserRequest)
        .pipe(takeUntil(this.destroy$))
        .subscribe({
          next: () => {
            this.isLoading.set(false);
            this.toast.showSuccess(this.translate.instant('users.cadastro.toast.created'));
            this.router.navigate(['/change-over-control/users/listagem']);
          },
          error: (err: HttpErrorResponse) => {
            this.isLoading.set(false);
            let message = err.error?.message || this.translate.instant('users.cadastro.toast.errorCreate');
            if (message.includes('Registration number already exists')) {
              message = this.translate.instant('users.cadastro.toast.duplicateUser');
            }
            this.toast.showError(message);
          },
        });
    }
  }

  private hasUnsavedChanges(): boolean {
    return this.form.dirty
      || this.isAdmin()
      || this.modulePermissions().some(p => p.selectedRoleId != null);
  }

  onCancel(): void {
    if (this.isViewMode() || !this.hasUnsavedChanges()) {
      this.router.navigate(['/change-over-control/users/listagem']);
      return;
    }

    const ref = this.dialog.open(AppModalConfirmation, {
      data: {
        title: this.isEditMode()
          ? this.translate.instant('users.cadastro.cancelModal.editTitle')
          : this.translate.instant('users.cadastro.cancelModal.registrationTitle'),
        content: this.translate.instant('users.cadastro.cancelModal.content'),
      },
    });
    ref.afterClosed().subscribe((confirmed: boolean) => {
      if (confirmed) {
        this.router.navigate(['/change-over-control/users/listagem']);
        this.toast.showInfo(this.translate.instant('users.cadastro.toast.editCancelled'));
      }
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}
