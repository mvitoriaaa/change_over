import {Component, computed, EventEmitter, inject, OnInit, Output} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {AppButtonComponent} from "../../app-button/app-button.component";
import {MatHint, MatInput, MatLabel} from "@angular/material/input";
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatIconButton} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {FormControl, FormsModule, ReactiveFormsModule} from '@angular/forms';
import {MatDialogRef} from '@angular/material/dialog';
import {AppModalChecklist} from '../../app-modal-checklist/app-modal-checklist';
import {CommonModule} from '@angular/common';
import {RegisterService, Resource} from '../../../services/register-service';
import {NotificationService} from '../../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {GenericDropdownComponent} from '../../../shared/filter/generic-dropdown/generic-dropdown';
import {ResourceCategory, resourceCategoryOptions} from '../../../shared/enums/resource-category';
import {ResourceCategoryLabelPipe} from '../../../shared/pipes/resource-category-label.pipe';

@Component({
  selector: 'app-resource',
  imports: [
    AppButtonComponent,
    MatFormFieldModule,
    MatHint,
    MatInput,
    MatLabel,
    MatIconModule,
    MatIconButton,
    FormsModule,
    ReactiveFormsModule,
    CommonModule,
    TranslatePipe,
    GenericDropdownComponent,
    ResourceCategoryLabelPipe,
  ],
  templateUrl: './app-resource.html',
  styleUrl: './app-resource.scss',
})
export class AppResource implements OnInit{

  descricaoRecurso: string = '';
  readonly categoryControl = new FormControl<ResourceCategory | null>(null);
  editandoRecursoId: number | null = null;
  private editandoRecursoOriginal: Resource | null = null;
  recursos: Resource[] = [];
  listaRecursos: Resource[] = [];

  @Output() recursosAtualizados = new EventEmitter<Resource[]>();
  private toastService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);

  private readonly langChange = toSignal(this._translate.onLangChange, {initialValue: null});
  protected readonly categoryOptions = computed(() => {
    this.langChange();
    return resourceCategoryOptions(this._translate);
  });

  constructor(
    private dialogRef: MatDialogRef<AppModalChecklist>,
    private registerService: RegisterService
  ) {}

  ngOnInit(): void {
    this.carregarRecursos();
  }

  adicionarRecurso(): void {
    const descricao = this.descricaoRecurso.trim();
    const category = this.categoryControl.value;
    if (!descricao || !category) return;

    if (this.editandoRecursoId !== null) {
      const id = this.editandoRecursoId;
      this.registerService.updateResource(id, descricao, category).subscribe({
        next: () => {
          this.descricaoRecurso = '';
          this.categoryControl.reset();
          this.editandoRecursoId = null;
          this.editandoRecursoOriginal = null;
          this.carregarRecursos();
          this.toastService.showSuccess(this._translate.instant('checklistModals.resource.success.updated'));
        },
        error: (error) => {
          // Restaura o item removido em caso de erro
          if (this.editandoRecursoOriginal) {
            this.recursos.unshift(this.editandoRecursoOriginal);
          }
          this.editandoRecursoId = null;
          this.editandoRecursoOriginal = null;
          console.error('Erro ao atualizar recurso:', error);
          this.toastService.showError(this._translate.instant('checklistModals.resource.errors.update'));
        },
      });
    } else {
      this.registerService.createResource(descricao, category).subscribe({
        next: (response: Resource) => {
          this.recursos.unshift(response);
          this.recursosAtualizados.emit(this.recursos);
          this.descricaoRecurso = '';
          this.categoryControl.reset();
          this.toastService.showSuccess(this._translate.instant('checklistModals.resource.success.created'));
        },
        error: (error) => {
          console.error('Erro ao adicionar recurso:', error);
          this.toastService.showError(this._translate.instant('checklistModals.resource.errors.create'));
        },
      });
    }
  }

  removerRecurso(recurso: Resource): void {
    this.registerService.deleteResource(recurso.id).subscribe({
      next: () => {
        this.carregarRecursos()
        this.toastService.showSuccess(this._translate.instant('checklistModals.resource.success.removed'))
      },
      error: (error) => {
        console.error('Erro ao remover recurso', error);
        this.toastService.showError(this._translate.instant('checklistModals.resource.errors.remove'))
      },
    });
  }

  editarRecurso(index: number): void {
    const recurso = this.recursos[index];
    this.descricaoRecurso = recurso.description;
    this.categoryControl.setValue(recurso.category);
    this.editandoRecursoId = recurso.id;
    this.editandoRecursoOriginal = { ...recurso };
    this.recursos.splice(index, 1);
    this.recursosAtualizados.emit(this.recursos);
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  atualizarListaDeRecursos(novaLista: Resource[]): void {
    this.listaRecursos = novaLista;
  }

  carregarRecursos(): void {
    this.registerService.getResources().subscribe({
      next: (response: Resource[]) => {
        this.recursos = response;
        this.recursosAtualizados.emit(this.recursos);
      },
      error: (error) => {
        console.error('Erro ao carregar recursos:', error);
      },
    });
  }

}
