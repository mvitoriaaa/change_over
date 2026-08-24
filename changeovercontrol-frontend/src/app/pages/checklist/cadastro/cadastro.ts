import {
  ChangeDetectorRef,
  Component,
  computed,
  EventEmitter,
  inject,
  input,
  model,
  OnDestroy,
  OnInit,
  output,
  Output,
  OutputEmitterRef,
  signal,
  WritableSignal
} from '@angular/core';
import {AppBreadcrumbComponent} from '../../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../../components/app-tittle/app-title.component';
import {MatExpansionPanelTitle} from '@angular/material/expansion';
import {MatFormField, MatInputModule} from '@angular/material/input';
import {FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators} from '@angular/forms';
import {CdkDrag, CdkDragDrop, CdkDropList} from '@angular/cdk/drag-drop';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {MatIconModule} from '@angular/material/icon';
import {MatTooltipModule} from '@angular/material/tooltip';
import {
  ApprovalFlow,
  ChecklistDetails,
  ChecklistPayload,
  ChecklistService,
  Department,
  DragDropItem,
  Post,
  UserApprovalChecklist
} from '../../../services/checklist/checklist-service';
import {CommonModule, Location} from '@angular/common';
import {concat, last, Subject, takeUntil} from 'rxjs';
import {NotificationService} from '../../../services/notification-service';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelectModule} from '@angular/material/select';
import {ActivatedRoute, Router} from '@angular/router';
import {AuthService} from '../../../services/auth.service';
import {StatusChecklist} from '../../../shared/enums/statusChecklist';

import {MatDialog} from '@angular/material/dialog';
import {AppModalChecklistResource} from '../../../components/app-modal-checklist-resource/app-modal-checklist-resource';
import {
  AppModalChecklistRequirements
} from '../../../components/app-modal-checklist-requirements/app-modal-checklist-requirements';
import {AppModalChecklistSubitens} from '../../../components/app-modal-checklist-subitens/app-modal-checklist-subitens';
import {ApprovalPerson, HistoryApproval} from '../../../components/app-history-approval/app-history-approval';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {MatDivider} from '@angular/material/divider';
import {AppModalChecklistComments} from '../../../components/app-modal-checklist-comments/app-modal-checklist-comments';
import {StatusFormatPipe} from '../../../shared/pipes/status-format-pipe';
import {MatIconButton} from '@angular/material/button';
import {RegisterService} from '../../../services/register-service';

interface NavigationState {
  checklist?: ChecklistDetails;
}

@Component({
  selector: 'app-cadastro',
  imports: [
    CommonModule,
    AppBreadcrumbComponent,
    AppTitleComponent,
    MatExpansionPanelTitle,
    FormsModule,
    MatFormField,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    CdkDropList,
    CdkDrag,
    AppButtonComponent,
    MatIconModule,
    MatTooltipModule,
    ReactiveFormsModule,
    HistoryApproval,
    GenericDropdownComponent,
    TranslatePipe,
    MatDivider,
    StatusFormatPipe,
    MatIconButton,
  ],
  templateUrl: './cadastro.html',
  styleUrl: './cadastro.scss'
})

export class Cadastro implements OnInit, OnDestroy {

  isDuplicate = false;
  private editModeOverride: 'view' | 'edit' | undefined = undefined;
  formChanged = output<boolean>();
  mudou = true;
  public Status = StatusChecklist;
  title = input<string>('');
  approve = input<boolean>(false);
  displayTitle = computed(() => {
    this.langTick();
    return this.title() || this._translate.instant('checklist.cadastro.formTitle');
  });
  approvalFlowPeople: ApprovalPerson[] = [];
  protected canApprove: WritableSignal<boolean> = signal(false);
  private observationDebounceTimer: any;

  editingItem: { id: number; position: number; checklistId: number } | null = null;
  private toastService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);
  private readonly langTick = signal(0);
  private registerService = inject(RegisterService);
  protected currentPersonFlows: WritableSignal<ApprovalPerson[]> = signal([]);

  constructor(
    private location: Location,
    private checklistService: ChecklistService,
    private fb: FormBuilder,
    private router: Router,
    private route: ActivatedRoute,
    private cdr: ChangeDetectorRef,
    private authService: AuthService,
  ) {
    this.form = this.fb.group({
      templateName: ['', [Validators.required]],
      approvalObservation: [{value: '', disabled: true}, [Validators.maxLength(150)]],

      auxform: this.fb.group({
        post: ['', [Validators.required]],
        department: ['', [Validators.required]],
        description: ['', [Validators.required, Validators.maxLength(200)]],
        activityTime: ['', [Validators.required, Validators.min(1)]]
      }),

      approval: [{value: null, disabled: true}, [Validators.required]],
    });

    this._translate.onLangChange.pipe(takeUntil(this.destroy$)).subscribe(() => {
      this.langTick.update(v => v + 1);
    });
  }

  ngOnInit(): void {
    this.loadPosts();
    this.loadDepartments();
    this.loadApprovals();
    this.calculateAndUpdateTotalActivityTime();
    this.updateAuxFormState();

    this.form.get('templateName')?.valueChanges.subscribe(() => {
      this.formChanged.emit(true);
      this.updateAuxFormState();
    });

    this.form.get('approvalObservation')?.valueChanges.subscribe(newObservation => {
      this.onApprovalObservationChange(newObservation);
    });


    const auxForm = this.form.get('auxform') as FormGroup;

    auxForm.get('post')?.valueChanges.subscribe(newValue => {
      this.formChanged.emit(true);
    });

    auxForm.get('department')?.valueChanges.subscribe(newValue => {
      this.formChanged.emit(true);
    });

    auxForm.get('description')?.valueChanges.subscribe(newValue => {
      this.formChanged.emit(true);
    });

    auxForm.get('activityTime')?.valueChanges.subscribe(newValue => {
      this.formChanged.emit(true);
    });

    if (auxForm) {
      auxForm.valueChanges.subscribe(() => {
        this.cdr.detectChanges();
      });
    }

    const loggedUserName = this.authService.getUserName();
    this.createdBy.set(loggedUserName);

    if (this.isEditMode()) {
      this.isVisibility = this.isEditMode() === 'view' || this.isEditMode() === 'review';
    }

    this.route.paramMap.subscribe(params => {
      const navState = this.router.getCurrentNavigation()?.extras.state as NavigationState & { duplicated?: boolean };
      const idParam = params.get('id');

      if (navState?.checklist) {
        if ((navState as any).duplicated) {
          this.editModeOverride = 'edit';
          navState.checklist.templateName = '';
          this.isDuplicate = true;
        } else {
          this.isDuplicate = false;
        }
        this.populateForm(navState.checklist);
      } else if (idParam) {
        // Se tem id na rota, busca do backend
        const id = Number(idParam);
        if (!isNaN(id)) {
          this.checklistService.getChecklistById(id).subscribe({
            next: (checklist) => {
              this.isDuplicate = checklist.duplicate === true;
              this.populateForm(checklist);
            },
            error: (error) => {
              console.error('Erro ao buscar checklist pelo id:', error);
            }
          });
        }
      }
    });
  }


  private updateSavedAt(): void {
    const checklistId = this.currentChecklistId() ?? this.checklistEdit()?.id;

    if (!checklistId) {
      return;
    }

    this.checklistService.getChecklistById(checklistId).subscribe({
      next: checklist => {
        this.salvoEm = checklist.savedAt;
        this.cdr.detectChanges();
      }
    });
  }

  private fromFlowToUsersApprove(): void {

  }

  private onApprovalObservationChange(observation: string): void {
    if (this.observationDebounceTimer) {
      clearTimeout(this.observationDebounceTimer);
    }

    if (this.approve()) {
      return;
    }

    const checklistId = this.checklistEdit()?.id;
    if (!checklistId) {
      return;
    }

    this.observationDebounceTimer = setTimeout(() => {
      if (observation !== null && observation !== undefined) {
        this.updateChecklistObservation(checklistId, observation);
      }
    }, 1000);
  }

  private updateChecklistObservation(checklistId: number, observation: string): void {
    this.checklistService.updateChecklistObservation(checklistId, observation).subscribe({
      next: (response) => {
        if (this.checklistEdit()) {
          this.checklistEdit.set({
            ...this.checklistEdit()!,
            observation: response.observation
          });

        }
        this.updateSavedAt();


      },
      error: (error) => {
        console.error('Erro ao atualizar observação:', error);

        const errorMessage = error?.error?.message || 'Erro ao salvar observação automaticamente.';
        this.toastService.showError(errorMessage);
      }
    });
  }

  ngOnDestroy(): void {

    if (this.observationDebounceTimer) {
      clearTimeout(this.observationDebounceTimer);
    }

    this.destroy$.next();
    this.destroy$.complete();
  }

  breadcrumbs = computed(() => {
    this.langTick();
    return [
      {label: this._translate.instant('breadcrumb.checklist')},
      {label: this._translate.instant('checklist.cadastro.breadcrumb.registration')},
    ];
  });

  isEditMode = input<"view" | 'edit' | 'review' | undefined>(undefined);
  onEdit: OutputEmitterRef<{ payload: any, toApprove: boolean }> = output();
  @Output() newDragDropItemAdded: EventEmitter<DragDropItem> = new EventEmitter<DragDropItem>();
  checklistEdit = model<ChecklistDetails | undefined>(undefined);

  isVisibility = false;
  totalActivityTime: string = '00:00:00';
  posts = signal<Post[]>([]);
  private rawDepartments = signal<{ id: string, name: string, description: string }[]>([]);
  departments = computed(() => {
    this.langTick();
    return this.rawDepartments().map(d => ({
      ...d,
      description: this._translate.instant('departments.' + d.name),
    }));
  });

  currentChecklistId = signal<number | null>(null);
  approvalRegistered = signal(false);
  originalApprovalId = signal<number | undefined>(undefined);
  commentsMap = new Map<number, number>();

  createdBy = signal<string>('');
  approvals = signal<ApprovalFlow[]>([]);
  private destroy$ = new Subject<void>();
  form: FormGroup;
  dragDropItems: DragDropItem[] = [];
  nextId = 1;
  readonly dialog = inject(MatDialog);
  requirementsMap = new Map<number, number[]>();

  selectedApproval?: number;
  approvalObservation: string = '';
  salvoEm: string = '';

  private loadPosts(): void {
    this.checklistService.getAllPosts().subscribe({
      next: (response: Post[]) => {
        this.posts.set(response);
      },
      error: (error) => {
        console.error('Erro ao carregar os posts:', error);
      },
    });
  }


  private loadDepartments(): void {
    this.checklistService.getAllDepartments().subscribe({
      next: (response: Department[]) => {
        const convertedDepartments = response.map(department => ({
          ...department,
          id: String(department.id),
        }));
        this.rawDepartments.set(convertedDepartments);
      },
      error: (error) => {
        console.error('Erro ao carregar os Departments:', error);
      },
    })
  }

  private loadApprovals(): void {
    this.checklistService.getAllApprovals(true).subscribe({
      next: (response: ApprovalFlow[]) => {

        this.approvals.set(response);
        const checklist = this.checklistEdit();
        if (checklist) {
          this.populateForm(checklist);
        }
      },
      error: (error) => {
        console.error('Erro ao carregar aprovações:', error);
      }
    });
  }


  private loadUserApprovals(): void {
    const idChecklist = this.checklistEdit()?.id;

    if (!idChecklist) return;

    this.checklistService.getAllUserApprovals(idChecklist).subscribe({
      next: (response: UserApprovalChecklist[]) => {
        const approvesIds: string[] = [];

        this.approvalFlowPeople = response.map(approval => {
          // Verifica se tem substitutos (temporaryRegistrations)
          const hasSubstitutes = approval.absenceSigns &&
            approval.absenceSigns.length > 0 &&
            approval.absenceSigns.some(absenceSign =>
              absenceSign.temporaryRegistrations &&
              absenceSign.temporaryRegistrations.length > 0
            );

          if (approval.responsibility === "APPROVE" && approval.status === "PENDING") {
            if (hasSubstitutes) {
              // Se tem substitutos, adiciona APENAS as matrículas dos substitutos
              approval.absenceSigns.forEach(absenceSign => {
                if (absenceSign.temporaryRegistrations && absenceSign.temporaryRegistrations.length > 0) {
                  absenceSign.temporaryRegistrations.forEach(tempReg => {
                    if (tempReg.user && tempReg.user.registrationNumber) {
                      approvesIds.push(tempReg.user.registrationNumber);
                    }
                  });
                }
              });
            } else {
              // Se NÃO tem substitutos, adiciona a matrícula do usuário principal
              approvesIds.push(approval.userRegistration);
            }
          }

          return {
            name: approval.name || 'Nome não informado',
            status: this.normalizeStatus(approval.status),
            validateAt: approval.validateAt,
            responsibility: approval.responsibility,
            userRegistration: approval.userRegistration,
            absenceSign: approval.absenceSigns,
          }
        });

        const userRegistration: string = this.authService.getUserId();
        this.canApprove.set(approvesIds.includes(userRegistration));
      },
      error: (error) => {
        console.error('Erro ao carregar aprovações:', error);
        this.toastService.showError(this._translate.instant('checklist.cadastro.errors.loadApprovals'));
      }
    });
  }

  private normalizeStatus(status: string): 'pending' | 'approved' | 'rejected' {
    const normalizedStatus = status?.toLowerCase();

    if (['approved', 'pending', 'rejected'].includes(normalizedStatus)) {
      return normalizedStatus as 'pending' | 'approved' | 'rejected';
    }

    return 'approved';
  }


  onSubmit(): void {
    const auxForm: FormGroup = this.form.controls['auxform'] as FormGroup;

    if (!auxForm || !auxForm.valid) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.incompleteItem'));
      return;
    }

    const activityTimeValue = Number(auxForm.value.activityTime);
    if (isNaN(activityTimeValue) || activityTimeValue <= 0) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.invalidActivityTime'));
      return;
    }

    if (this.editingItem) {
      this.updateExistingItem(auxForm, activityTimeValue);
    } else {
      this.createNewItem(auxForm, activityTimeValue);
    }
  }

  private updateExistingItem(auxForm: FormGroup, activityTimeValue: number): void {
    if (!this.editingItem) return;

    const updateData = {
      id: this.editingItem.id,
      checklistId: this.editingItem.checklistId,
      position: this.editingItem.position,
      postId: Number(auxForm.value.post),
      departmentId: Number(auxForm.value.department),
      description: auxForm.value.description,
      activityTime: this.convertMinutesToLocalTime(activityTimeValue)
    };

    this.checklistService.updateChecklistItem(updateData).subscribe({
      next: (response) => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.itemUpdated'));

        const post = this.getNameById(this.posts(), auxForm.value.post);
        const department = this.getDepartmentById(auxForm.value.department);

        const updatedDisplayItem: DragDropItem = {
          id: response.id,
          id_item: response.id,
          postId: response.postId ?? auxForm.value.post,
          postName: post.name || 'Não encontrado',
          position: response.position,
          departmentId: response.departmentId ?? auxForm.value.department,
          departmentName: department?.description || 'Não encontrado',
          description: response.description,
          activityTime: activityTimeValue,
        };

        this.dragDropItems.push(updatedDisplayItem);
        this.dragDropItems.sort((a, b) => b.position - a.position);

        this.refreshTotalActivityTime();

        if (this.getCommentCount(this.editingItem!.id) > 0) {
          this.clearCommentsForItem(this.editingItem!.id);
        }
        this.updateSavedAt();

        this.clearEditingState();
        auxForm.reset();
      },
      error: (error) => {
        const errorMessage = error?.error?.message || 'Erro ao atualizar item do checklist.';
        this.toastService.showError(errorMessage);
        console.error('Erro ao atualizar item do checklist:', error);

        this.reloadChecklistItems();
      }
    });
  }

  private clearCommentsForItem(id_item: number): void {
    this.checklistService.deleteCommentsByChecklistItem(id_item).subscribe({
      next: () => {
        const newMap = new Map(this.commentsMap);
        newMap.set(id_item, 0);
        this.commentsMap = newMap;
        this.cdr.detectChanges();
      },
      error: () => {
      }
    });
  }

  private createNewItem(auxForm: FormGroup, activityTimeValue: number): void {
    let checklistId: number | null = null;

    if (this.isEditMode() === 'edit' && this.checklistEdit()?.id) {
      checklistId = this.checklistEdit()!.id;
    } else {
      checklistId = this.currentChecklistId();
    }

    if (!checklistId) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.createFirstChecklist'));
      return;
    }

    const nextPosition = this.dragDropItems.length + 1;

    const itemData = {
      checklistId: checklistId,
      position: nextPosition,
      postId: Number(auxForm.value.post),
      departmentId: Number(auxForm.value.department),
      description: auxForm.value.description,
      activityTime: this.convertMinutesToLocalTime(activityTimeValue)
    };

    this.checklistService.createChecklistItem(itemData).subscribe({
      next: (response) => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.itemAdded'));

        const post = this.getNameById(this.posts(), auxForm.value.post);
        const department = this.getDepartmentById(auxForm.value.department);

        const newDisplayItem: DragDropItem = {
          id: response.id,
          id_item: response.id,
          postId: response.postId ?? auxForm.value.post,
          postName: post.name || 'Não encontrado',
          position: response.position,
          departmentId: response.departmentId ?? auxForm.value.department,
          departmentName: department?.description || 'Não encontrado',
          description: response.description,
          activityTime: activityTimeValue,
        };

        this.dragDropItems = [newDisplayItem, ...this.dragDropItems];
        this.dragDropItems.sort((a, b) => b.position - a.position);

        this.refreshTotalActivityTime();


        auxForm.reset();

        this.updateAuxFormState();
        this.updateSavedAt();

      },
      error: (error) => {
        const errorMessage = error?.error?.message || 'Erro ao adicionar item ao checklist.';
        this.toastService.showError(errorMessage);
        console.error('Erro ao criar item do checklist:', error);
      }
    });
  }

  private reloadChecklistItems(): void {
    if (this.checklistEdit()?.id) {
      this.checklistService.getChecklistById(this.checklistEdit()!.id).subscribe({
        next: (checklist) => {
          this.populateForm(checklist);
          this.editingItem = null;
        },
        error: (error) => {
          console.error('Erro ao recarregar itens:', error);
        }
      });
    }
  }

  onApprovalChange(selectedApproval: number): void {
    this.selectedApproval = selectedApproval;
    const flow: ApprovalFlow | undefined = this.approvals().find(approval => approval.id === selectedApproval);

    if (flow) {
      this.setApprovalPersonsBeforeApproved(flow)
    }
  }

  private setApprovalPersonsBeforeApproved(flow: ApprovalFlow): void {
    const auxList: ApprovalPerson[] = [];
    for (let person of flow.registration) {
      auxList.push({
        name: person.user.fullName,
        responsibility: person.responsibility as any,
        userRegistration: person.user.registrationNumber,
        status: 'pending'
      });
    }
    this.currentPersonFlows.set(auxList);
  }

  editItem(item: any): void {
    this.form.patchValue({
      auxform: {
        post: item.postId,
        department: item.departmentId,
        description: item.description || '',
        activityTime: item.activityTime || '',
      },
    });

    this.editingItem = {
      id: item.id || item.id_item,
      position: item.position,
      checklistId: this.currentChecklistId() || this.checklistEdit()?.id || 0
    };

    this.enableAuxFormForEditing();

    this.dragDropItems = this.dragDropItems.filter(dragItem =>
      dragItem.id !== item.id && dragItem.id_item !== item.id_item && dragItem.position !== item.position
    );
  }

  private enableAuxFormForEditing(): void {
    const auxForm = this.form.get('auxform') as FormGroup;
    if (auxForm) {
      auxForm.enable();

      auxForm.get('post')?.enable();
      auxForm.get('department')?.enable();
      auxForm.get('description')?.enable();
      auxForm.get('activityTime')?.enable();

      this.cdr.detectChanges();
    }
  }

  private clearEditingState(): void {
    this.editingItem = null;
    this.updateAuxFormState();
    this.cdr.detectChanges();
  }

  handleReject(): void {
    let reprovarDTO = {
      checklistId: this.currentChecklistId() ?? this.checklistEdit()?.id ?? null,
      justification: "Testando"
    }

    this.checklistService.reject(reprovarDTO).subscribe({
      next: () => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.checklistAnalyzed'));
        this.router.navigate(['/change-over-control/checklist/listagem']);
      },
      error: () => {
        const errorMessage = this._translate.instant('checklist.cadastro.errors.rejectError');
        this.toastService.showError(errorMessage);
      }
    });
  }

  handleApproval(): void {
    const checklistId = this.currentChecklistId() ?? this.checklistEdit()?.id ?? null;

    this.checklistService.approval(checklistId).subscribe({
      next: () => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.checklistAnalyzed'));
        this.router.navigate(['/change-over-control/checklist/listagem']);
      },
      error: () => {
        const errorMessage = this._translate.instant('checklist.cadastro.errors.approveError');
        this.toastService.showError(errorMessage);
      }
    });
  }

  onSendForApproval(): void {
    if (this.dragDropItems.length === 0) {
      this.toastService.showInfo(this._translate.instant('checklist.cadastro.errors.noItemsBeforeSend'));
      return;
    }

    let checklistId: number | null = null;

    if (this.isEditMode() === 'edit' && this.checklistEdit()?.id) {
      checklistId = this.checklistEdit()!.id;
    } else {
      checklistId = this.currentChecklistId();
    }

    if (!checklistId) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.saveBeforeSend'));
      return;
    }

    this.checklistService.pending(checklistId).subscribe({
      next: () => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.sendApproval'));
        this.router.navigate(['/change-over-control/checklist/listagem']);
      },
      error: () => {
        const errorMessage = this._translate.instant('checklist.cadastro.errors.sendApprovalError');
        this.toastService.showError(errorMessage);
      }
    });
  }

  private getNameById<T extends { id: string | number; name: string }>(
    list: T[],
    id: string | number
  ): { id: string | number; name?: string } {
    const item = list.find(element => String(element.id) === String(id));
    return item ? {id: item.id, name: item.name} : {id, name: 'Não encontrado'};
  }

  /**
   * O backend retorna `departmentName` como a descrição já traduzida (ex.: "Engenharia"),
   * não o código bruto (`department.name`, ex.: "ENG") usado por `departments()`. Por isso a
   * busca do departamento por id usa a lista crua (`rawDepartments`), e a busca por texto usa
   * `description`, nunca `name`.
   */
  private getDepartmentById(id: string | number): { id: string, name: string, description: string } | undefined {
    return this.rawDepartments().find(d => String(d.id) === String(id));
  }

  private getDepartmentByDescription(description: string): {
    id: string,
    name: string,
    description: string
  } | undefined {
    return this.rawDepartments().find(d => d.description === description);
  }

  translateDepartmentName(departmentName: string): string {
    const dept = this.getDepartmentByDescription(departmentName);
    if (dept) return this._translate.instant('departments.' + dept.name);
    return departmentName;
  }

  convertMinutesToLocalTime(minutes: number): string {
    const hours = Math.floor(minutes / 60);
    const remainingMinutes = minutes % 60;

    return `${hours.toString().padStart(2, '0')}:${remainingMinutes
      .toString()
      .padStart(2, '0')}:00`;
  }

  private calculateTotalActivityTime(): string {
    const totalMinutes = this.dragDropItems.reduce((sum, item) => sum + item.activityTime, 0);
    return this.convertMinutesToLocalTime(totalMinutes);
  }

  private calculateAndUpdateTotalActivityTime(): void {
    this.totalActivityTime = this.calculateTotalActivityTime();
  }

  /**
   * O tempo total considera requisitos entre itens (caminho crítico), calculado pelo backend.
   * Por isso, após qualquer mutação de item ou requisito, o valor exibido é buscado do
   * checklist salvo em vez de recalculado localmente (que seria apenas a soma de todos os itens).
   */
  private refreshTotalActivityTime(): void {
    const checklistId = this.currentChecklistId() ?? this.checklistEdit()?.id;
    if (!checklistId) return;

    this.checklistService.getChecklistById(checklistId).subscribe({
      next: (checklist) => {
        const totalTimeMinutes = checklist.totalTime ? this.getMinutesFromTime(checklist.totalTime) : 0;
        this.totalActivityTime = this.convertMinutesToLocalTime(totalTimeMinutes);
      },
      error: () => {
      }
    });
  }

  public cancel(): void {
    this.router.navigate(['/change-over-control/checklist/listagem'])
  }

  getMinutesFromTime(time: string): number {
    if (!time) {
      return 0;
    }
    const [hours, minutes] = time.split(':').map(Number);
    return hours * 60 + minutes;
  }

  private populateForm(checklist: ChecklistDetails): void {
    this.cdr.detectChanges();

    const selectedApproval = this.approvals().find(
      approval => approval?.id === checklist.approvalFlows?.id
    );

    this.form.patchValue({
      templateName: checklist.templateName || '',
      approval: selectedApproval?.id
    });
    this.form.get('approvalObservation')?.setValue(checklist.observation || '', {emitEvent: false});

    this.selectedApproval = selectedApproval?.id;
    if (selectedApproval) this.setApprovalPersonsBeforeApproved(selectedApproval);
    this.originalApprovalId.set(selectedApproval?.id);

    this.checklistEdit.set(checklist);
    this.loadUserApprovals();

    if (this.isEditMode() === 'edit' && checklist.id && !this.isDuplicate) {
      this.currentChecklistId.set(checklist.id);
    }

    this.configureFormState();

    this.salvoEm = checklist.savedAt;
    this.createdBy.set(checklist.createdBy || '');

    const totalTimeMinutes = checklist.totalTime
      ? this.getMinutesFromTime(checklist.totalTime)
      : 0;

    this.totalActivityTime = this.convertMinutesToLocalTime(totalTimeMinutes);

    this.dragDropItems = (checklist.itens || []).map((item) => {
      const post = this.posts().find(p => p.name === item.postName);
      const department = this.getDepartmentByDescription(item.departmentName);

      return {
        id: item.id ?? undefined,
        id_item: item.id,
        postId: post?.id ?? 0,
        postName: item.postName,
        departmentId: department?.id ?? 0,
        departmentName: item.departmentName,
        description: item.description || '',
        activityTime: this.getMinutesFromTime(item.activityTime),
        position: item.position || 0,
      };
    });

    this.dragDropItems.sort((a, b) => b.position - a.position);
    this.loadAllRequirements();
    this.loadAllComments();
    this.mudou = false;
    this.formChanged.emit(this.mudou);
  }

  private configureFormState(): void {
    if (this.isEditMode() === 'view' || this.isEditMode() === 'review') {
      this.form.disable({emitEvent: false});
      const auxForm = this.form.get('auxform') as FormGroup;
      if (auxForm) {
        auxForm.disable({emitEvent: false});
      }
      this.isVisibility = true;
    } else if (this.isEditMode() === 'edit') {
      this.enableFormForEditing();
      this.isVisibility = false;
    } else {
      this.updateAuxFormState();
      this.isVisibility = false;
    }
  }

  private enableFormForEditing(): void {
    this.form.get('approvalObservation')?.enable({emitEvent: false});
    this.form.get('approval')?.enable();

    const auxForm = this.form.get('auxform') as FormGroup;
    if (auxForm) {
      auxForm.enable();
      auxForm.get('post')?.enable();
      auxForm.get('department')?.enable();
      auxForm.get('description')?.enable();
      auxForm.get('activityTime')?.enable();
    }

    if (this.isDuplicate) {
      this.form.get('templateName')?.enable();
    } else {
      this.form.get('templateName')?.disable();
    }

    this.cdr.detectChanges();
  }

  updateAuxFormState(): void {
    const auxForm = this.form.get('auxform') as FormGroup;

    if (this.isEditMode() === 'edit') {
      auxForm?.enable();
      auxForm?.get('post')?.enable();
      auxForm?.get('department')?.enable();
      auxForm?.get('description')?.enable();
      auxForm?.get('activityTime')?.enable();
    } else {
      const hasChecklistId = this.currentChecklistId() !== null;
      const isEditing = this.editingItem !== null;

      if (hasChecklistId || isEditing) {
        auxForm?.enable();

        auxForm?.get('post')?.enable();
        auxForm?.get('department')?.enable();
        auxForm?.get('description')?.enable();
        auxForm?.get('activityTime')?.enable();
      } else {
        auxForm?.disable();
      }
    }
    this.cdr.detectChanges();
  }

  resetPartNumberSelect(): void {
    this.isVisibility = false;
    this.cdr.detectChanges();
  }

  deleteItem(item: DragDropItem): void {
    // Obter o ID real do item para deletar no backend
    const itemId = item.id || item.id_item;

    if (!itemId) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.deleteItemNotFound'));
      return;
    }

    // Chamar o service para deletar o item no backend
    this.checklistService.deleteChecklistItem(itemId).subscribe({
      next: () => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.itemDeleted'));

        this.dragDropItems = this.dragDropItems.filter(dragItem =>
          dragItem.id !== itemId && dragItem.id_item !== itemId
        );

        this.reorderItemPositions();
        this.persistReorderedPositions();

        this.refreshTotalActivityTime();
        this.loadAllRequirements();
        this.formChanged.emit(true);
        this.updateSavedAt();

      },
      error: (error) => {
        const errorMessage = error?.error?.message || 'Erro ao excluir item do checklist.';
        this.toastService.showError(errorMessage);
        console.error('Erro ao excluir item do checklist:', error);
      }
    });
  }

  private reorderItemPositions(): void {
    this.dragDropItems.sort((a, b) => a.position - b.position);

    this.dragDropItems.forEach((item, index) => {
      item.position = index + 1;
    });

    this.dragDropItems.sort((a, b) => b.position - a.position);
  }

  private persistReorderedPositions(): void {
    const checklistId = (this.isEditMode() === 'edit' && this.checklistEdit()?.id)
      ? this.checklistEdit()!.id
      : this.currentChecklistId();

    if (!checklistId || this.dragDropItems.length === 0) {
      return;
    }

    const requests = this.dragDropItems.map(item =>
      this.checklistService.updateChecklistItem({
        id: item.id || item.id_item!,
        checklistId,
        position: item.position,
        postId: Number(item.postId),
        departmentId: Number(item.departmentId),
        description: item.description,
        activityTime: this.convertMinutesToLocalTime(item.activityTime)
      })
    );

    concat(...requests).pipe(last()).subscribe({
      error: (error) => {
        console.error('Erro ao reordenar posições após exclusão:', error);
        this.toastService.showError(this._translate.instant('checklist.cadastro.errors.reorderError'));
      }
    });
  }

  drop(event: CdkDragDrop<DragDropItem[]>): void {
    if (event.previousIndex === event.currentIndex) {
      return;
    }

    const items = [...this.dragDropItems];

    const movedItem = items[event.previousIndex];
    items.splice(event.previousIndex, 1);
    items.splice(event.currentIndex, 0, movedItem);

    const updatedItems = items.map((item, index) => ({
      ...item,
      position: items.length - index // Posição decrescente
    }));

    const itemsToUpdate = updatedItems.filter((updatedItem, index) => {
      const originalItem = this.dragDropItems.find(item =>
        (item.id && item.id === updatedItem.id) ||
        (item.id_item && item.id_item === updatedItem.id_item)
      );
      return originalItem && originalItem.position !== updatedItem.position;
    });

    if (itemsToUpdate.length === 0) {
      this.dragDropItems = updatedItems;
      return;
    }

    this.updateItemsPositions(itemsToUpdate, updatedItems);
  }

  private updateItemsPositions(itemsToUpdate: DragDropItem[], updatedItems: DragDropItem[]): void {
    const checklistId = (this.isEditMode() === 'edit' && this.checklistEdit()?.id)
      ? this.checklistEdit()!.id
      : this.currentChecklistId()!;

    const requests = itemsToUpdate.map(item =>
      this.checklistService.updateChecklistItem({
        id: item.id || item.id_item!,
        checklistId,
        position: item.position,
        postId: Number(item.postId),
        departmentId: Number(item.departmentId),
        description: item.description,
        activityTime: this.convertMinutesToLocalTime(item.activityTime)
      })
    );

    concat(...requests).pipe(
      last()
    ).subscribe({
      next: () => {
        this.dragDropItems = updatedItems;
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.updatePositions'));
        this.updateSavedAt();

      },
      error: (error) => {
        console.error('Erro ao atualizar posição do item:', error);
        this.reloadChecklistItems();
        this.toastService.showError(this._translate.instant('checklist.cadastro.errors.updatePositionsError'));
      }
    });
  }

  openModalComments(item: any) {
    const dialogRef = this.dialog.open(AppModalChecklistComments, {
      autoFocus: false,
      data: {
        id_item: item.id_item,
        viewOnly: !this.approve(),
        isApproved: (this.checklistEdit()?.status as unknown as string) === StatusChecklist.APPROVED
      },
    });

    dialogRef.afterClosed().subscribe(() => {
      this.loadCommentsForItem(item.id_item);
    });
  }

  openModalSubItem(item: any) {
    const dialogRef = this.dialog.open(AppModalChecklistSubitens, {
      autoFocus: false,
      data: {
        id_item: item.id_item,
        post: item.postName,
        department: item.departmentName,
        description: item.description,
        viewOnly: this.isVisibility
      },
    });
  }

  openModalRequirements(item: any) {
    const dialogRef = this.dialog.open(AppModalChecklistRequirements, {
      autoFocus: false,
      data: {
        id_item: item.id_item,
        itens: this.dragDropItems,
        viewOnly: this.isVisibility
      },
    });

    dialogRef.afterClosed().subscribe(() => {
      this.loadRequirementsForItem(item.id_item);
      this.refreshTotalActivityTime();
    });
  }

  private loadAllRequirements(): void {
    const items = this.dragDropItems.filter(i => i.id_item);
    const newMap = new Map<number, number[]>();

    if (items.length === 0) {
      this.requirementsMap = newMap;
      this.cdr.detectChanges();
      return;
    }

    let pending = items.length;
    items.forEach(item => {
      this.registerService.getRequirementsByItemId(item.id_item!).subscribe({
        next: (data) => {
          newMap.set(item.id_item!, data.requirements.map((r: any) => r.idItem));
          if (--pending === 0) {
            this.requirementsMap = newMap;
            this.cdr.detectChanges();
          }
        },
        error: () => {
          if (--pending === 0) {
            this.requirementsMap = newMap;
            this.cdr.detectChanges();
          }
        }
      });
    });
  }

  private loadRequirementsForItem(id_item: number): void {
    this.registerService.getRequirementsByItemId(id_item).subscribe({
      next: (data) => {
        const newMap = new Map(this.requirementsMap);
        newMap.set(id_item, data.requirements.map((r: any) => r.idItem));
        this.requirementsMap = newMap;
        this.cdr.detectChanges();
      },
      error: () => {
      }
    });
  }

  protected getRequirementPositions(id_item: number): string {
    const requiredIds = this.requirementsMap.get(id_item) ?? [];
    if (requiredIds.length === 0) return '';
    const positions = requiredIds
      .map(reqId => this.dragDropItems.find(d => d.id_item === reqId)?.position)
      .filter((pos): pos is number => pos !== undefined)
      .sort((a, b) => a - b)
      .map(pos => `#${pos}`);
    return positions.join(', ');
  }

  protected getRequirementCount(id_item: number): number {
    return this.requirementsMap.get(id_item)?.length ?? 0;
  }

  private loadAllComments(): void {
    const items = this.dragDropItems.filter(i => i.id_item);
    const newMap = new Map<number, number>();

    if (items.length === 0) {
      this.commentsMap = newMap;
      this.cdr.detectChanges();
      return;
    }

    let pending = items.length;
    items.forEach(item => {
      this.checklistService.getChecklistItemComments(item.id_item!).subscribe({
        next: (comments) => {
          newMap.set(item.id_item!, comments.length);
          if (--pending === 0) {
            this.commentsMap = newMap;
            this.cdr.detectChanges();
          }
        },
        error: () => {
          if (--pending === 0) {
            this.commentsMap = newMap;
            this.cdr.detectChanges();
          }
        }
      });
    });
  }

  private loadCommentsForItem(id_item: number): void {
    this.checklistService.getChecklistItemComments(id_item).subscribe({
      next: (comments) => {
        const newMap = new Map(this.commentsMap);
        newMap.set(id_item, comments.length);
        this.commentsMap = newMap;
        this.cdr.detectChanges();
      },
      error: () => {
      }
    });
  }

  protected getCommentCount(id_item: number): number {
    return this.commentsMap.get(id_item) ?? 0;
  }

  protected hasAnyComments(): boolean {
    for (const count of this.commentsMap.values()) {
      if (count > 0) return true;
    }
    return false;
  }

  openModalResource(item: any) {
    const dialogRef = this.dialog.open(AppModalChecklistResource, {
      autoFocus: false,
      data: {
        id_item: item.id_item,
        viewOnly: this.isVisibility
      },
    });
  }

  isMainFormValid(): boolean {
    return !!this.form.get('templateName')?.value?.trim();
  }

  isAuxFormValid(): boolean {
    const auxForm = this.form.get('auxform') as FormGroup;
    if (!auxForm) return false;

    if (this.isEditMode() === 'edit' && this.dragDropItems.length > 0) {
      if (this.editingItem) {
        return auxForm.valid === true;
      }
      return true;
    }

    return auxForm.valid === true;
  }

  isAllFormsValid(): boolean {
    if (this.isEditMode() === 'view') {
      return false;
    }

    if (this.isEditMode() === 'edit') {
      return this.isAuxFormValid();
    }

    const checklistId = this.currentChecklistId();
    const hasChecklistId = checklistId !== null && checklistId !== undefined;
    const isEditing = this.editingItem !== null;

    return (hasChecklistId || isEditing) && this.isAuxFormValid();
  }

  onCreateBasicChecklist(): void {
    if (!this.isMainFormValid()) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.requiredFields'));
      return;
    }

    // Se duplicado, chama endpoint parcial
    if (this.isDuplicate && this.checklistEdit()?.id) {
      this.checklistService.updateChecklistTemplateName({
        checklistId: this.checklistEdit()!.id,
        templateName: this.form.value.templateName
      }).subscribe({
        next: (response) => {
          this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.checklistUpdated'));
          this.currentChecklistId.set(response.id);
          this.form.get('templateName')?.disable();
          this.form.get('approval')?.enable();
          this.form.get('approvalObservation')?.enable({emitEvent: false});
          this.updateAuxFormState();
          this.updateSavedAt();

        },
        error: (error) => {
          const errorMessage = error?.status === 409
            ? this._translate.instant('checklist.cadastro.errors.duplicateTemplateName')
            : this._translate.instant('checklist.cadastro.errors.saveChanges');
          this.toastService.showError(errorMessage);
        }
      });
      return;
    }

    if (this.currentChecklistId()) {
      return;
    }

    const checklistData: ChecklistPayload = {
      templateName: this.form.value.templateName,
      totalTime: '00:00:00',
      status: StatusChecklist.DRAFT,
      enable: true,
      observation: '',
    };

    const payload = {
      checklist: checklistData,
      itensChecklist: []
    };

    this.checklistService.createChecklistWithItems(payload).subscribe({
      next: (response) => {
        this.currentChecklistId.set(response.id);
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.savedAsDraft'));
        this.form.get('templateName')?.disable();
        this.form.get('approval')?.enable();
        this.form.get('approvalObservation')?.enable({emitEvent: false});
        this.updateAuxFormState();
        this.updateSavedAt();
      },
      error: (error) => {
        const errorMessage = error?.status === 409
          ? this._translate.instant('checklist.cadastro.errors.duplicateTemplateName')
          : this._translate.instant('checklist.cadastro.errors.saveChanges');
        this.toastService.showError(errorMessage);
      }
    });
  }

  navigateToListagem(): void {
    this.router.navigate(['/change-over-control/checklist/listagem']);
  }

  onApproveChecklist(): void {

    let checklistId: number | null = null;

    if (this.isEditMode() === 'edit' && this.checklistEdit()?.id) {
      checklistId = this.checklistEdit()!.id;
    } else {
      checklistId = this.currentChecklistId();
    }

    const approvalFlowId = this.selectedApproval;

    if (!checklistId) {
      this.toastService.showError(this._translate.instant('checklist.cadastro.errors.idNotFound'));
      return;
    }

    if (!approvalFlowId) {
      this.toastService.showWarning(this._translate.instant('checklist.cadastro.errors.noApprovalSelected'));
      return;
    }

    this.checklistService.approveChecklist(checklistId, approvalFlowId).subscribe({
      next: (response) => {
        this.toastService.showSuccess(this._translate.instant('checklist.cadastro.success.approvalFlowRegistered'));
        this.form.get('approval')?.disable();
        this.approvalRegistered.set(true);

        if (this.checklistEdit()) {
          this.checklistEdit.set({
            ...this.checklistEdit()!,
            status: response.status === 'APPROVED',
            uploadedAt: response.uploadedAt
          });
        }

        this.updateSavedAt();

      },
      error: (error) => {
        const errorMessage = error?.error?.message || 'Erro ao aprovar checklist.';
        this.toastService.showError(errorMessage);
        console.error('Erro ao aprovar checklist:', error);
      }
    });
  }

  navigateToHistory(): void {
    const checklist = this.checklistEdit();
    if (!checklist?.id) return;
    this.router.navigate(
      ['/change-over-control/checklist/history', checklist.id],
      {
        state: {
          templateName: checklist.templateName ?? '-',
          status: checklist.status?.toString() ?? '-'
        },
      }
    );
  }

  protected readonly ChecklistStatus = StatusChecklist;
  protected readonly onclick = onclick;
}
