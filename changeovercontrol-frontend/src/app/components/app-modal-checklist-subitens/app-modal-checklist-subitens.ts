import {Component, inject, Inject, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef} from "@angular/material/dialog";
import {MatFormField, MatInputModule} from '@angular/material/input';
import {MatFormFieldModule, MatLabel} from '@angular/material/form-field';
import {MatIconModule} from '@angular/material/icon';
import {CommonModule} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {AppButtonComponent} from '../app-button/app-button.component';
import {FormsModule} from '@angular/forms';
import {MatTooltipModule} from '@angular/material/tooltip';
import {AppModalChecklist} from '../app-modal-checklist/app-modal-checklist';
import {RegisterService} from '../../services/register-service';
import {NotificationService} from '../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

export interface Activity {
  id_item: number;
  post: string;
  department: string;
  description: string;
  itens: any[];
  viewOnly: boolean;
}

@Component({
  selector: 'app-modal-checklist-subitens',
  imports: [
    MatDialogActions,
    MatFormField,
    MatLabel,
    MatIconModule,
    CommonModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    AppButtonComponent,
    FormsModule,
    MatTooltipModule,
    TranslatePipe,
  ],
  templateUrl: './app-modal-checklist-subitens.html',
  styleUrl: './app-modal-checklist-subitens.scss',
})
export class AppModalChecklistSubitens implements OnInit{

  descricaoSubitem: string = '';
  subitens: { id: number; descricao: string }[] = [];

  private toastService = inject(NotificationService);
  private readonly _translate: TranslateService = inject(TranslateService);

  constructor(
    @Inject(MAT_DIALOG_DATA) public data: Activity,
    private dialogRef: MatDialogRef<AppModalChecklist>,
    private registerService: RegisterService
) {}

  ngOnInit(): void {
    this.popularSubitens();
  }

  adicionarSubitem(): void {
    const descricao = this.descricaoSubitem.trim();

    if (descricao) {
      this.registerService.registerSubItem(this.data.id_item, descricao).subscribe({
        next: (response) => {
          const newSubitem = { id: response.id, descricao };
          this.subitens.push(newSubitem);
          this.descricaoSubitem = '';
          this.toastService.showSuccess(this._translate.instant('checklistModals.subitens.success.added'))
        },
        error: (error) => {
          console.error('Erro ao adicionar subitem:', error);
          this.toastService.showError(this._translate.instant('checklistModals.subitens.errors.add'))
        },
      });
    }
  }

  editarSubitem(index: number, id_subitem: number): void {
    const subitem = this.subitens[index];
    this.descricaoSubitem = subitem.descricao;
    this.removerSubitem(id_subitem)
  }

  removerSubitem(index: number): void {
    this.registerService.deleteSubItem(this.data.id_item, index).subscribe({
      next: () => {
        this.subitens.splice(index, 1);
        this.popularSubitens();
        this.toastService.showSuccess(this._translate.instant('checklistModals.subitens.success.removed'))
      },
      error: (error) => {
        console.error('Erro ao remover subitem:', error);
        this.toastService.showError(this._translate.instant('checklistModals.subitens.errors.remove'))
      },
    });

  }

  closeModal(): void {
    this.dialogRef.close();
  }

  textNotFound(): string {
    return 'Nenhum subitem cadastrado';
  }

  popularSubitens(): void {
    this.registerService.getSubItemsById(this.data.id_item).subscribe({
      next: (response) => {
        this.subitens = response
          .map((subitem) => ({
            id: subitem.id,
            descricao: subitem.description,
          }))
          .sort((a, b) => a.id - b.id);
      },
      error: (error) => {
        console.error('Erro ao obter sub-itens:', error);
      },
    });
  }

}
