import {Component, effect, inject, OnDestroy, OnInit, signal, untracked, WritableSignal} from '@angular/core';
import {toObservable, toSignal} from '@angular/core/rxjs-interop';
import {MatDialog} from '@angular/material/dialog';
import {CommonModule} from '@angular/common';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatExpansionModule} from '@angular/material/expansion';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatRadioModule} from '@angular/material/radio';
import {MatCheckboxModule} from '@angular/material/checkbox';
import {CdkDrag, CdkDragDrop, CdkDropList, moveItemInArray} from '@angular/cdk/drag-drop';
import {
  AppBreadcrumbComponent,
  BreadcrumbItem
} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {NotificationService} from '../../../services/notification-service';
import {FlowCreateRequest, FlowService, FlowUpdateRequest, WahaGroup} from '../../../services/flow-service';
import {Department, UserService} from '../../../services/user-service';
import {FlowConfig} from '../flow-config';
import {combineLatest, Subject} from 'rxjs';
import {debounceTime, map, takeUntil} from 'rxjs/operators';
import {PhoneMaskPipe} from '../../../shared/pipes/phone-mask-pipe';
import {HttpErrorResponse} from '@angular/common/http';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

const OBSERVER_VALUE = 'OBSERVER';

interface FlowItem {
  position: number;        // display sequence (1..N), recomputed after every mutation
  insertionOrder: number;  // stable counter assigned at insertion; sort tiebreaker within same ordinal
  responsibilityOrdinal: number;
  responsibility: string;
  responsibilityLabel: string;
  funcionario: string;
  matricula: string;
  departamento: string;
  delayMinutes: number;
  celularCorporativo: string;
  emailCorporativo: string;
}

@Component({
  selector: 'app-flow-cadastro',
  standalone: true,
  templateUrl: './cadastro.html',
  styleUrls: ['./cadastro.scss'],
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatExpansionModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
    MatRadioModule,
    MatCheckboxModule,
    CdkDropList,
    CdkDrag,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    GenericDropdownComponent,
    TranslatePipe,
  ],
  providers: [PhoneMaskPipe],
})
export class FlowCadastro implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly toastService = inject(NotificationService);
  private readonly flowService = inject(FlowService);
  private readonly userService = inject(UserService);
  private readonly dialog = inject(MatDialog);
  private readonly phoneMask = inject(PhoneMaskPipe);
  private readonly translate = inject(TranslateService);

  config: FlowConfig = inject(ActivatedRoute).snapshot.data['flowConfig'];
  breadcrumbs = signal<BreadcrumbItem[]>([]);
  form!: FormGroup;
  flowItems = signal<FlowItem[]>([]);
  responsibilities = signal<{ value: string; description: string }[]>([]);
  useToList = signal<{ value: string; description: string }[]>([]);
  wahaGroups = signal<WahaGroup[]>([]);
  isLoading = signal<boolean>(false);
  isLoadingGroups: WritableSignal<boolean> = signal(false);
  isSequential = signal<boolean>(false);
  registrationSectionEnabled = signal<boolean>(this.config.mode !== 'AUTO_SCALE');
  isEditMode = signal(false);
  isViewMode = signal(false);
  editingFlowId = signal<number | null>(null);
  headerSaved = signal(false);

  pageTitle = toSignal(
    combineLatest([
      this.translate.stream(this.config.formTitle),
      this.translate.stream('flow.viewPrefix'),
      this.translate.stream('flow.editPrefix'),
      toObservable(this.isViewMode),
      toObservable(this.isEditMode),
    ]).pipe(
      map(([title, viewPrefix, editPrefix, isView, isEdit]) => {
        if (isView) return `${viewPrefix} — ${title}`;
        if (isEdit) return `${editPrefix} — ${title}`;
        return title;
      })
    ),
    {initialValue: ''}
  );

  private insertionCounter = 0;
  private editingInsertionOrder: number | null = null;
  private tempMatricula = '';
  private isManualSearch = false;
  /** Matricula being edited — excluded from duplicate check. */
  private editingMatricula = '';
  private rawResponsibilityList: { value: string; description: string }[] = [];
  private rawUseToList: { value: string; description: string }[] = [];
  private readonly destroy$ = new Subject<void>();
  private readonly matriculaSearch$ = new Subject<string>();

  constructor() {
    effect(() => {
      const respList = this.responsibilities();
      if (respList.length === 0) return;
      untracked(() => {
        this.flowItems.update(items =>
          items.map(item => {
            const respIndex = respList.findIndex(r => r.value === item.responsibility);
            const resp = respList[respIndex];
            return {
              ...item,
              responsibilityLabel: (resp?.description ?? item.responsibility).replace(/^\d+°\s*-\s*/, ''),
            };
          })
        );
      });
    });
  }

  ngOnInit(): void {
    this.config = this.route.snapshot.data['flowConfig'];
    this.initializeForm();
    this.loadResponsibilities();

    this.translate.onLangChange.pipe(takeUntil(this.destroy$)).subscribe(() => {
      this.applyResponsibilitiesTranslation();
      if (this.config.showUseTo) {
        this.applyUseToTranslation();
      }
    });

    this.matriculaSearch$.pipe(
      debounceTime(700),
      takeUntil(this.destroy$),
    ).subscribe(matricula => this.searchUsuarioByMatricula(matricula));

    if (this.config.showUseTo) {
      this.loadUseToList();
    }
    if (this.config.showSequential) {
      this.form.get('sequential')?.valueChanges.subscribe(v => this.isSequential.set(v === true));
    }
    if (this.config.mode === 'AUTO_SCALE') {
      this.form.get('sendWhatsapp')?.valueChanges.pipe(takeUntil(this.destroy$)).subscribe(checked => {
        const ctrl = this.form.get('whatsappGroupId');
        if (checked) {
          this.loadWahaGroups();
          ctrl?.setValidators([Validators.required]);
        } else {
          ctrl?.clearValidators();
          ctrl?.setValue(null, {emitEvent: false});
        }
        ctrl?.updateValueAndValidity({emitEvent: false});
      });
      this.form.get('sendEmail')?.valueChanges.pipe(takeUntil(this.destroy$)).subscribe(checked => {
        this.registrationSectionEnabled.set(!!checked);
        if (checked) {
          this.form.get('auxform')?.enable({emitEvent: false});
          this.disableAutoFilledFields();
        } else {
          this.form.get('auxform')?.disable({emitEvent: false});
        }
      });
    }

    const idParam = this.route.snapshot.paramMap.get('id');
    const urlSegment = this.route.snapshot.url[0]?.path;

    if (idParam) {
      const isView = urlSegment === 'view';
      this.isViewMode.set(isView);
      this.isEditMode.set(!isView);
      this.editingFlowId.set(Number(idParam));
      this.breadcrumbs.set((isView ? this.config.viewBreadcrumbs : this.config.editBreadcrumbs) as BreadcrumbItem[]);
      this.loadForEdit(Number(idParam), isView);
    } else {
      this.breadcrumbs.set(this.config.formBreadcrumbs as BreadcrumbItem[]);
    }
  }

  private loadForEdit(id: number, viewMode: boolean): void {
    this.headerSaved.set(true);
    this.isLoading.set(true);
    this.flowService.getFlowById(id).pipe(takeUntil(this.destroy$)).subscribe({
      next: (flow) => {
        this.form.patchValue({
          nome: flow.title,
          sequential: flow.sequential,
          useTo: flow.useTo,
          enabled: flow.enabled,
        });

        if (this.config.mode === 'AUTO_SCALE') {
          this.loadWahaGroups();
          const sendEmailValue = flow.sendEmail ?? false;
          this.form.get('sendEmail')?.setValue(sendEmailValue, {emitEvent: false});
          this.registrationSectionEnabled.set(sendEmailValue);
          if (sendEmailValue) {
            this.form.get('auxform')?.enable({emitEvent: false});
            this.disableAutoFilledFields();
          } else {
            this.form.get('auxform')?.disable({emitEvent: false});
          }
          this.form.get('sendWhatsapp')?.setValue(flow.sendWhatsapp ?? false, {emitEvent: false});
          this.form.get('whatsappGroupId')?.setValue(flow.whatsappGroupId ?? null, {emitEvent: false});
          const whatsappCtrl = this.form.get('whatsappGroupId');
          if (flow.sendWhatsapp) {
            whatsappCtrl?.setValidators([Validators.required]);
          } else {
            whatsappCtrl?.clearValidators();
          }
          whatsappCtrl?.updateValueAndValidity({emitEvent: false});
        }

        if (this.config.showSequential) {
          this.isSequential.set(flow.sequential);
        }

        const registrations = flow.registration ?? [];
        const items: FlowItem[] = registrations
          .sort((a, b) => (a.position ?? 0) - (b.position ?? 0))
          .map((reg, idx) => {
            const user = reg.user;
            const respList = this.responsibilities();
            const respIndex = respList.findIndex(r => r.value === reg.responsibility);
            const resp = respList[respIndex];
            const ordinal = reg.responsibility === OBSERVER_VALUE ? 999 : respIndex;
            return {
              position: reg.position ?? idx + 1,
              insertionOrder: idx,
              responsibilityOrdinal: ordinal,
              responsibility: reg.responsibility,
              responsibilityLabel: (resp?.description ?? reg.responsibility).replace(/^\d+°\s*-\s*/, ''),
              funcionario: user ? `${user.registrationNumber} - ${user.fullName}` : reg.registrationNumber,
              matricula: user?.registrationNumber ?? reg.registrationNumber,
              departamento: this.formatDepartments(user?.departments ?? []),
              delayMinutes: reg.delayMinutes ?? 0,
              celularCorporativo: this.phoneMask.transform(user?.corporatePhoneNumber ?? ''),
              emailCorporativo: user?.corporateEmail ?? '',
            } satisfies FlowItem;
          });

        this.insertionCounter = items.length;
        this.flowItems.set(items);

        if (viewMode) {
          this.form.disable();
        }
        this.isLoading.set(false);
      },
      error: () => {
        this.toastService.showError(this.translate.instant('messages.error.loadFlowFailed'));
        this.isLoading.set(false);
        this.router.navigate([this.config.listRoute]);
      },
    });
  }

  private initializeForm(): void {
    const delayValidators = this.config.showDelayMinutes
      ? [Validators.required, Validators.min(1)]
      : [];
    const useToValidators = this.config.showUseTo ? [Validators.required] : [];

    this.form = this.fb.group({
      nome: ['', [Validators.required, Validators.maxLength(20)]],
      sequential: [false],
      useTo: [null, useToValidators],
      enabled: [true],
      sendEmail: [this.config.mode !== 'AUTO_SCALE'],
      sendWhatsapp: [false],
      whatsappGroupId: [null],
      auxform: this.fb.group({
        responsibility: [null, [Validators.required]],
        funcionario: ['', [Validators.required]],
        departamento: [''],
        delayMinutes: [null, delayValidators],
        celularCorporativo: [''],
        emailCorporativo: [''],
      }),
    });

    this.disableAutoFilledFields();
    if (this.config.mode === 'AUTO_SCALE') {
      this.form.get('auxform')?.disable({emitEvent: false});
    }
  }

  private loadResponsibilities(): void {
    this.flowService.getResponsibilityList(this.config.isChecklist).subscribe({
      next: (list) => {
        this.rawResponsibilityList = list;
        this.applyResponsibilitiesTranslation();
      },
      error: () => this.toastService.showError(this.translate.instant('messages.error.flowLoadResponsibilitiesFailed')),
    });
  }

  private applyResponsibilitiesTranslation(): void {
    const translated = this.rawResponsibilityList.map(item => ({
      ...item,
      description: this.translate.instant(`userResponsibility.${item.value}`)
    }));
    const nonObserver = translated.filter(item => item.value !== OBSERVER_VALUE);
    const observer = translated.filter(item => item.value === OBSERVER_VALUE);
    const labeled = this.config.mode === 'AUTO_SCALE'
      ? nonObserver.map((item, i) => ({...item, description: `${i + 1}° - ${item.description}`}))
      : nonObserver;
    this.responsibilities.set([...labeled, ...observer]);
  }

  private loadUseToList(): void {
    this.flowService.getUseToList(this.config.isChecklist).subscribe({
      next: (list) => {
        this.rawUseToList = list;
        this.applyUseToTranslation();
      },
      error: () => this.toastService.showError(this.translate.instant('messages.error.flowLoadUseToListFailed')),
    });
  }

  private applyUseToTranslation(): void {
    this.useToList.set(
      this.rawUseToList.map(item => ({...item, description: this.translate.instant(`useTo.${item.value}`)}))
    );
  }

  private loadWahaGroups(): void {
    this.isLoadingGroups.set(true);
    this.flowService.getWahaGroups().then((list: WahaGroup[]) => {
      this.wahaGroups.set(list);
    }).catch((err: HttpErrorResponse) => {
      this.toastService.showError(this.translate.instant('messages.error.flowLoadWhatsAppGroupsFailed'));
    }).finally(
      () => this.isLoadingGroups.set(false)
    );
  }

  protected validateMatriculaInput(value: string): void {
    const match = value?.trim().match(/^(\d+)(\s*-\s*[a-zA-ZÀ-ÿ\s]+)?$/);
    const isMatriculaFormat = !!match;

    if (value && isMatriculaFormat) {
      this.matriculaSearch$.next(value.trim());
    } else if (!value || value.trim().length === 0) {
      this.clearUserFields();
    } else if (!match) {
      this.clearUserFields();
      this.form.get('auxform.funcionario')?.setValue('');
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  private searchUsuarioByMatricula(matricula: string): void {
    this.isLoading.set(true);
    this.userService.searchUserByRegistration(matricula).subscribe({
      next: (user) => {
        // this.enableAutoFilledFields();
        this.form.patchValue({
          auxform: {
            // Item 6: display as "Matricula - Nome Completo"
            funcionario: `${user.registrationNumber} - ${user.fullName}`,
            departamento: this.formatDepartments(user.departments || []),
            celularCorporativo: this.phoneMask.transform(user.corporatePhoneNumber || ''),
            emailCorporativo: user.corporateEmail || '',
          },
        });
        this.disableAutoFilledFields();

        const ctrl = this.form.get('auxform.funcionario');
        ctrl?.markAsTouched();
        ctrl?.markAsDirty();
        ctrl?.updateValueAndValidity();
        this.tempMatricula = user.registrationNumber;
        this.isLoading.set(false);
      },
      error: () => {
        if (this.isManualSearch) {
          this.toastService.showError(this.translate.instant('messages.error.flowEmployeeNotFound'));
          this.isManualSearch = false;
        } else {
          this.clearUserFields();
        }
        this.isLoading.set(false);
      },
    });
  }

  private disableAutoFilledFields(): void {
    this.form.get('auxform.departamento')?.disable();
    this.form.get('auxform.celularCorporativo')?.disable();
    this.form.get('auxform.emailCorporativo')?.disable();
  }

  private clearUserFields(): void {
    this.form.get('auxform.departamento')?.setValue('');
    this.form.get('auxform.celularCorporativo')?.setValue('');
    this.form.get('auxform.emailCorporativo')?.setValue('');
    this.tempMatricula = '';
  }

  private resetAuxForm(enableFirsCheck: boolean = true): void {
    this.form.get('auxform')?.reset();
    this.disableAutoFilledFields();
    this.tempMatricula = '';
    this.editingInsertionOrder = null;
    this.editingMatricula = '';
    if (!enableFirsCheck) {
      this.headerSaved.set(true);
    }
  }

  public headerNotSaved(): void {
    this.headerSaved.set(false);
  }

  private formatDepartments(departments: Department[]): string {
    if (!departments || departments.length === 0) return 'N/A';
    return departments.map(d => {
      const key = 'departments.' + d.name;
      const translated = this.translate.instant(key);
      return translated !== key ? translated : d.description;
    }).join(', ');
  }

  adicionarNivel(): void {
    if (this.form.get('auxform')?.invalid) {
      this.toastService.showError(this.translate.instant('messages.error.flowFillRequired'));
      return;
    }

    const auxVal = (this.form.get('auxform') as FormGroup).getRawValue();

    // Item 4: prevent duplicate — skip check only when editing the same employee
    const isDuplicate = this.flowItems().some(
      i => i.matricula === this.tempMatricula && i.matricula !== this.editingMatricula
    );
    if (isDuplicate) {
      this.toastService.showError(this.translate.instant('messages.error.flowDuplicateEmployee'));
      return;
    }

    const resp = this.responsibilities().find(r => r.value === auxVal.responsibility);
    const respIndex = this.responsibilities().findIndex(r => r.value === auxVal.responsibility);
    const ordinal = auxVal.responsibility === OBSERVER_VALUE ? 999 : respIndex;

    const insertionOrder = this.editingInsertionOrder ?? this.insertionCounter++;
    this.editingInsertionOrder = null;
    this.editingInsertionOrder = null;
    this.editingMatricula = '';

    const newItem: FlowItem = {
      position: 0,  // set by reindex below
      insertionOrder,
      responsibilityOrdinal: ordinal,
      responsibility: auxVal.responsibility,
      responsibilityLabel: (resp?.description ?? auxVal.responsibility).replace(/^\d+°\s*-\s*/, ''),
      funcionario: auxVal.funcionario,
      matricula: this.tempMatricula,
      departamento: auxVal.departamento || 'N/A',
      delayMinutes: auxVal.delayMinutes ?? 0,
      celularCorporativo: auxVal.celularCorporativo || '',
      emailCorporativo: auxVal.emailCorporativo || '',
    };

    if (this.config.showSequential && this.isSequential()) {
      this.flowItems.update(items => this.resequenceItems([...items, newItem]));
    } else {
      this.flowItems.update(items => this.applySortAndReindex([...items, newItem]));
    }
    this.resetAuxForm(false);
    this.toastService.showSuccess(this.translate.instant('messages.success.flowLevelAdded'));
    this.saveRegistrations();
  }

  /**
   * For sequential approval flows: non-OBSERVER items keep their array order with
   * positions renumbered 1..N; OBSERVER (Ciência) items are appended at the end.
   */
  /** Sorts by ordinal then insertionOrder, then renumbers position 1..N. Used by AUTO_SCALE and approval non-sequential. */
  private applySortAndReindex(items: FlowItem[]): FlowItem[] {
    const sorted = [...items].sort((a, b) => {
      if (a.responsibility === OBSERVER_VALUE && b.responsibility !== OBSERVER_VALUE) return 1;
      if (a.responsibility !== OBSERVER_VALUE && b.responsibility === OBSERVER_VALUE) return -1;
      if (a.responsibilityOrdinal !== b.responsibilityOrdinal) return a.responsibilityOrdinal - b.responsibilityOrdinal;
      return a.insertionOrder - b.insertionOrder;
    });
    return sorted.map((item, idx) => ({...item, position: idx + 1}));
  }

  /** For sequential approval: keeps current array order (user-defined via drag), OBSERVER at end. */
  private resequenceItems(items: FlowItem[]): FlowItem[] {
    const nonObserver = items.filter(i => i.responsibility !== OBSERVER_VALUE);
    const observer = items.filter(i => i.responsibility === OBSERVER_VALUE);
    return [
      ...nonObserver.map((item, idx) => ({...item, position: idx + 1})),
      ...observer.map((item, idx) => ({...item, position: nonObserver.length + idx + 1})),
    ];
  }

  editItem(item: FlowItem): void {
    this.editingInsertionOrder = item.insertionOrder;
    this.editingMatricula = item.matricula;

    // this.enableAutoFilledFields();
    this.form.patchValue({
      auxform: {
        responsibility: item.responsibility,
        funcionario: item.funcionario,
        departamento: item.departamento,
        delayMinutes: item.delayMinutes,
        celularCorporativo: item.celularCorporativo,
        emailCorporativo: item.emailCorporativo,
      },
    });
    this.disableAutoFilledFields();
    this.tempMatricula = item.matricula;
    this.flowItems.update(items => items.filter(i => i.position !== item.position));
  }

  deleteItem(position: number): void {
    if (this.config.mode === 'AUTO_SCALE' && this.registrationSectionEnabled() && this.flowItems().length === 1) {
      this.toastService.showError(this.translate.instant('flow.messages.emailRegistrationRequired'));
      return;
    }
    this.flowItems.update(items => {
      const filtered = items.filter(i => i.position !== position);
      return (this.config.showSequential && this.isSequential())
        ? this.resequenceItems(filtered)
        : this.applySortAndReindex(filtered);
    });
    this.toastService.showSuccess(this.translate.instant('messages.success.flowLevelRemoved'));
    this.saveRegistrations();
  }

  drop(event: CdkDragDrop<FlowItem[]>): void {
    const items = [...this.flowItems()];
    const draggedItem = items[event.previousIndex];
    const nonObserverCount = items.filter(i => i.responsibility !== OBSERVER_VALUE).length;

    let targetIndex = event.currentIndex;
    if (draggedItem.responsibility === OBSERVER_VALUE) {
      targetIndex = Math.max(targetIndex, nonObserverCount);
    } else {
      targetIndex = Math.min(targetIndex, nonObserverCount - 1);
    }

    if (targetIndex === event.previousIndex) return;

    moveItemInArray(items, event.previousIndex, targetIndex);

    if (this.config.showSequential && this.isSequential()) {
      // Sequential approval: drag order is the user-defined sequence
      this.flowItems.set(items.map((item, index) => ({...item, position: index + 1})));
    } else {
      // AUTO_SCALE / non-sequential: reassign insertionOrder by new array position within each
      // ordinal group so that intra-group drag is preserved after re-sort
      const groupCounters = new Map<number, number>();
      const reordered = items.map(item => {
        const base = item.responsibilityOrdinal * 10000;
        const count = groupCounters.get(item.responsibilityOrdinal) ?? 0;
        groupCounters.set(item.responsibilityOrdinal, count + 1);
        return {...item, insertionOrder: base + count};
      });
      this.flowItems.set(this.applySortAndReindex(reordered));
      this.insertionCounter = this.flowItems().length;
    }
    this.saveRegistrations();
  }

  getSequenciaDisplay(item: FlowItem): string {
    return item.responsibility === OBSERVER_VALUE ? '–' : String(item.position);
  }

  get tableClass(): string {
    if (this.config.mode === 'AUTO_SCALE') return 'table-escalada';
    return this.isSequential() ? 'table-approval-seq' : 'table-approval';
  }

  onCancel(): void {
    this.router.navigate([this.config.listRoute]);
  }

  onSave(): void {
    const val = this.form.getRawValue();
    const nomeInvalid = !val.nome || val.nome.trim() === '';
    const useToInvalid = this.config.showUseTo && !val.useTo;
    const whatsappGroupInvalid = this.config.mode === 'AUTO_SCALE' && val.sendWhatsapp && !val.whatsappGroupId;
    if (nomeInvalid || useToInvalid || whatsappGroupInvalid || this.flowItems().length === 0) {
      this.form.markAllAsTouched();
      return;
    }

    const useTo = this.config.showUseTo ? val.useTo : this.config.mode;
    const autoScaleFields = this.config.mode === 'AUTO_SCALE' ? {
      sendEmail: val.sendEmail ?? true,
      sendWhatsapp: val.sendWhatsapp ?? false,
      whatsappGroupId: val.whatsappGroupId ?? null,
    } : {};
    this.isLoading.set(true);

    if (this.isEditMode()) {
      const updatePayload: FlowUpdateRequest = {
        title: val.nome,
        sequential: this.config.showSequential ? (val.sequential ?? true) : true,
        useTo,
        enabled: true,
        ...autoScaleFields,
        registration: this.flowItems().map((item, index) => ({
          position: index + 1,
          responsibility: item.responsibility,
          delayMinutes: item.delayMinutes,
          registrationNumber: item.matricula,
        })),
      };
      this.flowService.updateFlow(this.editingFlowId()!, updatePayload).pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.isLoading.set(false);
          this.toastService.showSuccess(this.translate.instant('messages.success.flowUpdated'));
          this.router.navigate([this.config.listRoute]);
        },
        error: () => {
          this.isLoading.set(false);
          this.toastService.showError(this.translate.instant('messages.error.flowUpdateFailed'));
        },
      });
    } else {
      const createPayload: FlowCreateRequest = {
        title: val.nome,
        sequential: this.config.showSequential ? (val.sequential ?? true) : true,
        useTo,
        enabled: true,
        ...autoScaleFields,
        registration: this.flowItems().map((item, index) => ({
          position: index + 1,
          responsibility: item.responsibility,
          delayMinutes: item.delayMinutes,
          registrationNumber: item.matricula,
        })),
      };
      this.flowService.createFlow(createPayload).pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.form.reset();
          this.flowItems.set([]);
          this.insertionCounter = 0;
          this.tempMatricula = '';
          this.isLoading.set(false);
          this.toastService.showSuccess(this.translate.instant('messages.success.flowCreated'));
          this.router.navigate([this.config.listRoute]);
        },
        error: (error) => {
          this.isLoading.set(false);
          this.toastService.showError(this.translate.instant('messages.error.flowCreateFailed'));
        },
      });
    }
  }

  onSubmit(): void {
    this.adicionarNivel();
  }

  get isHeaderPristine(): boolean {
    const headerControls = ['nome', 'sequential', 'useTo', 'sendEmail', 'sendWhatsapp', 'whatsappGroupId'];
    return headerControls.every(name => {
      const ctrl = this.form.get(name);
      return !ctrl || ctrl.pristine;
    });
  }

  get isHeaderInvalid(): boolean {
    const val = this.form.getRawValue();
    const nomeInvalid = !val.nome || val.nome.trim() === '';
    const useToInvalid = this.config.showUseTo && !val.useTo;
    const whatsappGroupInvalid = this.config.mode === 'AUTO_SCALE' && val.sendWhatsapp && !val.whatsappGroupId;
    const channelInvalid = this.config.mode === 'AUTO_SCALE' && !val.sendEmail && !val.sendWhatsapp;
    const registrationInvalid = this.isEditMode() && this.config.mode === 'AUTO_SCALE' && !!val.sendEmail && this.flowItems().length === 0;
    return nomeInvalid || useToInvalid || whatsappGroupInvalid || channelInvalid || registrationInvalid;
  }

  saveFlowHeader(): void {
    if (this.isHeaderInvalid) {
      this.form.get('nome')?.markAsTouched();
      this.form.get('useTo')?.markAsTouched();
      return;
    }

    const val = this.form.getRawValue();
    const useTo = this.config.showUseTo ? val.useTo : this.config.mode;
    const autoScaleFields = this.config.mode === 'AUTO_SCALE' ? {
      sendEmail: val.sendEmail ?? true,
      sendWhatsapp: val.sendWhatsapp ?? false,
      whatsappGroupId: val.whatsappGroupId ?? null,
    } : {};
    this.isLoading.set(true);

    if (this.isEditMode()) {
      const updatePayload: FlowUpdateRequest = {
        title: val.nome,
        sequential: this.config.showSequential ? (val.sequential ?? true) : true,
        useTo,
        enabled: true,
        ...autoScaleFields,
        registration: this.flowItems().map((item, index) => ({
          id: undefined,
          position: index + 1,
          responsibility: item.responsibility,
          delayMinutes: item.delayMinutes,
          registrationNumber: item.matricula,
        })),
      };
      this.flowService.updateFlow(this.editingFlowId()!, updatePayload).pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.isLoading.set(false);
          this.headerSaved.set(true);
          this.form.markAsPristine();
          this.toastService.showSuccess(this.translate.instant('messages.success.flowUpdated'));
        },
        error: (error: HttpErrorResponse) => {
          this.isLoading.set(false);

          if (this.config.mode === 'AUTO_SCALE') {
            if (error.status === 409 && error.error?.message?.includes('title already exists.')) {
              this.toastService.showError(this.translate.instant('messages.error.autoScaleDuplicateTitle'));
              return;
            }
            this.toastService.showError(this.translate.instant('messages.error.autoScaleHeaderSaveFailed'));
            return;
          }

          if (this.config.mode === 'approval') {
            if (error.status === 409 && error.error?.message?.includes('title already exists.')) {
              this.toastService.showError(this.translate.instant('messages.error.flowDuplicateTitle'));
              return;
            }
            this.toastService.showError(this.translate.instant('messages.error.flowHeaderSaveFailed'));
            return;
          }
        },
      });
    } else {
      const createPayload: FlowCreateRequest = {
        title: val.nome,
        sequential: this.config.showSequential ? (val.sequential ?? true) : true,
        useTo,
        enabled: true,
        ...autoScaleFields,
        registration: [],
      };
      this.flowService.createFlow(createPayload).pipe(takeUntil(this.destroy$)).subscribe({
        next: (response) => {
          this.editingFlowId.set(response.id);
          this.isEditMode.set(true);
          this.isLoading.set(false);
          this.headerSaved.set(true);
          this.toastService.showSuccess(this.translate.instant('messages.success.flowHeaderSaved'));
        },
        error: (error: HttpErrorResponse) => {
          this.isLoading.set(false);

          if (this.config.mode === 'AUTO_SCALE') {
            if (error.status === 409 && error.error.message.includes("title already exists.")) {
              this.toastService.showError(this.translate.instant('messages.error.autoScaleDuplicateTitle'));
              return;
            }
            this.toastService.showError(this.translate.instant('messages.error.autoScaleHeaderSaveFailed'));
            return;
          }

          if (this.config.mode === 'approval') {
            if (error.status === 409) {
              if (error.error.message.includes("title already exists.")) {
                this.toastService.showError(this.translate.instant('messages.error.flowDuplicateTitle'));
                return;
              }
            }

            this.toastService.showError(this.translate.instant('messages.error.flowHeaderSaveFailed'));
            return;
          }
        },
      });
    }
  }

  private saveRegistrations(): void {
    if (!this.editingFlowId()) return;

    const val = this.form.getRawValue();
    const useTo = this.config.showUseTo ? val.useTo : this.config.mode;
    const autoScaleFields = this.config.mode === 'AUTO_SCALE' ? {
      sendEmail: val.sendEmail ?? true,
      sendWhatsapp: val.sendWhatsapp ?? false,
      whatsappGroupId: val.whatsappGroupId ?? null,
    } : {};

    const updatePayload: FlowUpdateRequest = {
      title: val.nome,
      sequential: this.config.showSequential ? (val.sequential ?? true) : true,
      useTo,
      enabled: true,
      ...autoScaleFields,
      registration: this.flowItems().map((item, index) => ({
        id: undefined,
        position: index + 1,
        responsibility: item.responsibility,
        delayMinutes: item.delayMinutes,
        registrationNumber: item.matricula,
      })),
    };

    this.isLoading.set(true);
    this.flowService.updateFlow(this.editingFlowId()!, updatePayload).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.isLoading.set(false);

        if (this.config.mode === 'AUTO_SCALE') {
          this.toastService.showSuccess(this.translate.instant('messages.success.autoScaleSaved'));
          return;
        }

        if (this.config.mode === 'approval') {
          this.toastService.showSuccess(this.translate.instant('messages.success.flowUpdated'));
          return;
        }
      },
      error: () => {
        this.isLoading.set(false);

        if (this.config.mode === 'AUTO_SCALE') {
          this.toastService.showError(this.translate.instant('messages.error.autoScaleHeaderSaveFailed'));
          return;
        }

        if (this.config.mode === 'approval') {
          this.toastService.showError(this.translate.instant('messages.error.flowHeaderSaveFailed'));
          return;
        }
      },
    });
  }
}
