import {ChangeDetectorRef, Component, inject, Inject, OnInit} from '@angular/core';
import {AppButtonComponent} from "../app-button/app-button.component";
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef} from "@angular/material/dialog";
import {MatIconButton} from "@angular/material/button";
import {MatInputModule, MatLabel} from "@angular/material/input";
import {FormsModule, ReactiveFormsModule} from "@angular/forms";
import {MatIconModule} from '@angular/material/icon';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatSelectModule} from '@angular/material/select';
import {MatOptionModule} from '@angular/material/core';
import {MatTab, MatTabGroup} from '@angular/material/tabs';
import {AppResource} from './app-resource/app-resource';
import {CommonModule} from '@angular/common';
import {RegisterService, Resource} from '../../services/register-service';
import {Activity} from '../app-modal-checklist-subitens/app-modal-checklist-subitens';
import {NotificationService} from '../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {ResourceCategoryLabelPipe} from '../../shared/pipes/resource-category-label.pipe';

@Component({
  selector: 'app-modal-checklist-resource',
  imports: [
    AppButtonComponent,
    MatDialogActions,
    MatFormFieldModule,
    MatIconModule,
    MatIconButton,
    MatInputModule,
    MatLabel,
    ReactiveFormsModule,
    MatOptionModule,
    MatSelectModule,
    MatTab,
    MatTabGroup,
    AppResource,
    MatOptionModule,
    CommonModule,
    FormsModule,
    TranslatePipe,
    ResourceCategoryLabelPipe,
  ],
  templateUrl: './app-modal-checklist-resource.html',
  styleUrl: './app-modal-checklist-resource.scss'
})
export class AppModalChecklistResource implements OnInit {

  listaRecursos: Resource[] = [];
  listaSelecionados: { id: number; recurso: string; quantidade: number }[] = [];

  recursoSelecionado: Resource | null = null;
  quantidadeSelecionada: number | null = null;

  constructor(
    @Inject(MAT_DIALOG_DATA) public data: Activity,
    private dialogRef: MatDialogRef<AppModalChecklistResource>,
    private cdr: ChangeDetectorRef,
    private registerService: RegisterService
  ) {}

  private toastService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);

  ngOnInit(): void {
    this.carregarListaSelecionados();
    this.carregarRecursos();
  }

  carregarRecursos(): void {
    this.registerService.getResources().subscribe({
      next: (response: Resource[]) => {
        this.listaRecursos = response;
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Erro ao carregar recursos:', error);
      },
    });
  }

  atualizarListaDeRecursos(novaLista: Resource[]): void {
    this.listaRecursos = novaLista;
    this.carregarListaSelecionados();
    this.cdr.detectChanges();
  }

  adicionarItem(): void {
    if (this.recursoSelecionado && this.quantidadeSelecionada && this.quantidadeSelecionada > 0) {
      const recursoSelecionado = this.recursoSelecionado;
      const resourceId = recursoSelecionado.id;
      const checklistItensId = this.data.id_item;
      const quantity = this.quantidadeSelecionada;

      this.registerService.createResourceItem(resourceId, checklistItensId, quantity).subscribe({
        next: (response) => {
          this.listaSelecionados.push({
            id: response.id,
            recurso: recursoSelecionado.description,
            quantidade: quantity
          });

          this.recursoSelecionado = null;
          this.quantidadeSelecionada = null;
          this.toastService.showSuccess(this._translate.instant('checklistModals.resource.success.added'))
        },
        error: (error) => {
          this.toastService.showError(this._translate.instant('checklistModals.resource.errors.add'))
          console.error('Erro ao criar item de recurso:', error);
        }
      });
    }
  }

  editarItem(recurso: any): void {
    const recursoCorrespondente = this.listaRecursos.find(r => r.description === recurso.recurso);

    if (recursoCorrespondente) {
      this.recursoSelecionado = recursoCorrespondente;
    } else {
      this.toastService.showWarning(this._translate.instant('checklistModals.resource.errors.notFound'));
      return;
    }

    this.quantidadeSelecionada = recurso.quantidade;
    this.removerRecursoSelecionado(recurso);
  }

  carregarListaSelecionados(): void {
    const checklistItensId = this.data.id_item;

    this.registerService.getResourceItemsByChecklistId(checklistItensId).subscribe({
      next: (itens) => {

        this.listaSelecionados = itens.map(item => ({
          id: item.id,
          recurso: item.description,
          quantidade: item.quantity
        }));

        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Erro ao carregar itens selecionados:', error);
      }
    });
  }

  removerRecursoSelecionado(recurso: any): void {
    const resourceItemId = recurso.id;

    if (resourceItemId) {
      this.registerService.deleteChecklistResource(resourceItemId).subscribe({
        next: () => {
          this.toastService.showSuccess(this._translate.instant('checklistModals.resource.success.removed'));
          this.carregarListaSelecionados()
          this.cdr.detectChanges();
        },
        error: (error) => {
          this.toastService.showError(this._translate.instant('checklistModals.resource.errors.remove'));
          console.error('Erro ao remover o recurso selecionado:', error);
        }
      });
    } else {
      this.toastService.showError(this._translate.instant('checklistModals.resource.errors.invalidId'));
    }
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  textNotFound(): string {
    return 'Nenhum recurso cadastrado';
  }

}
