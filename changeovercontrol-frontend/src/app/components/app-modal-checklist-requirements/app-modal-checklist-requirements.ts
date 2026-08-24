import {ChangeDetectorRef, Component, inject, Inject, OnInit} from '@angular/core';
import {MatIconModule} from '@angular/material/icon';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef} from '@angular/material/dialog';
import {AppButtonComponent} from '../app-button/app-button.component';
import {MatInputModule, MatLabel} from '@angular/material/input';
import {FormsModule, ReactiveFormsModule} from '@angular/forms';
import {MatFormFieldModule} from '@angular/material/form-field';
import {CommonModule} from '@angular/common';
import {MatIconButton} from '@angular/material/button';
import {Activity} from '../app-modal-checklist-subitens/app-modal-checklist-subitens';
import {NotificationService} from '../../services/notification-service';
import {RegisterService} from '../../services/register-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {MatOptionModule} from '@angular/material/core';
import {MatSelectModule} from '@angular/material/select';

@Component({
  selector: 'app-modal-checklist-requirements',
  imports: [
    MatIconModule,
    MatDialogActions,
    AppButtonComponent,
    MatFormFieldModule,
    MatInputModule,
    MatLabel,
    ReactiveFormsModule,
    MatIconModule,
    FormsModule,
    CommonModule,
    MatIconButton,
    MatSelectModule,
    MatOptionModule,
    TranslatePipe,
  ],
  templateUrl: './app-modal-checklist-requirements.html',
  styleUrl: './app-modal-checklist-requirements.scss',
})
export class AppModalChecklistRequirements implements OnInit {

  listaRequisitos: { id: number, descricao: string }[] = [];
  itensDisponiveis: any[] = [];
  descricaoRequisito: string = '';
  selectedRequisito: any = null;

  private toastService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);

  constructor(
    @Inject(MAT_DIALOG_DATA) public data: Activity,
    private dialogRef: MatDialogRef<AppModalChecklistRequirements>,
    private cdr: ChangeDetectorRef,
    private registerService: RegisterService
  ) {
  }

  ngOnInit(): void {
    this.popularListaRequisitos();
    this.data.itens = this.data.itens.filter(item => item.id_item != this.data.id_item);
    this.atualizarItensDisponiveis();
  }

  adicionarRequisito(): void {
    if (!this.selectedRequisito) {
      console.warn('Nenhum requisito foi selecionado.');
      return;
    }

    const requisitoJaExiste = this.listaRequisitos.some(
      requisito => requisito.id === this.selectedRequisito.id_item
    );

    if (requisitoJaExiste) {
      this.toastService.showWarning(this._translate.instant('checklistModals.requirements.errors.duplicate'));
      this.selectedRequisito = null;
      return;
    }

    const dependentChecklistItemId = this.data.id_item;
    const requiredChecklistItemId = this.selectedRequisito.id_item;

    this.registerService.registerRequirement(dependentChecklistItemId, requiredChecklistItemId).subscribe({
      next: () => {
        this.listaRequisitos.push({ id: this.selectedRequisito.id_item, descricao: this.selectedRequisito.description });
        this.selectedRequisito = null;
        this.atualizarItensDisponiveis();
        this.toastService.showSuccess(this._translate.instant('checklistModals.requirements.success.added'));
      },
      error: (err) => {
        console.error('Erro ao adicionar o requisito:', err);
        this.toastService.showError(this._translate.instant('checklistModals.requirements.errors.add'));
      }
    });
  }

  removerRequisito(item: any): void {
    const dependentChecklistItemId = this.data.id_item;
    const requiredChecklistItemId = item.id;

    this.registerService.deleteRequirement(dependentChecklistItemId, requiredChecklistItemId).subscribe({
      next: () => {

        this.listaRequisitos = this.listaRequisitos.filter((requisito) => requisito.descricao !== item.descricao);
        this.atualizarItensDisponiveis();
        this.toastService.showSuccess(this._translate.instant('checklistModals.requirements.success.removed'));
      },
      error: (err) => {
        console.error('Erro ao remover o requisito:', err);
        this.toastService.showError(this._translate.instant('checklistModals.requirements.errors.remove'));
      }
    });
  }


  closeModal(): void {
    this.dialogRef.close();
  }

  textNotFound(): string {
    return 'Nenhum requisito cadastrado';
  }

  popularListaRequisitos(): void {
    this.registerService.getRequirementsByItemId(this.data.id_item).subscribe({
      next: (data) => {
        this.listaRequisitos = data.requirements.map(res => ({
          id: res.idItem,
          descricao: res.description
        }));
        this.atualizarItensDisponiveis();
      },
      error: (err) => {
        console.error('Erro ao buscar lista de requisitos', err);
      }
    });
  }

  private atualizarItensDisponiveis(): void {
    const idsRequisitos = new Set(this.listaRequisitos.map(requisito => requisito.id));
    this.itensDisponiveis = this.data.itens.filter(item => !idsRequisitos.has(item.id_item));
  }

}
