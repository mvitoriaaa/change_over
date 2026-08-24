import {Component, inject, signal, WritableSignal} from '@angular/core';
import {Cadastro} from '../cadastro/cadastro';
import {ActivatedRoute, Router} from '@angular/router';
import {ChecklistDetails, ChecklistService} from '../../../services/checklist/checklist-service';
import {NotificationService} from '../../../services/notification-service';
import {TranslateService} from '@ngx-translate/core';
import {Observable} from 'rxjs';

@Component({
  selector: 'app-cadastro-view',
  imports: [
    Cadastro
  ],
  templateUrl: './cadastro-view.html',
  styleUrl: './cadastro-view.scss',
})
export class CadastroView {
  checklist: WritableSignal<ChecklistDetails | undefined> = signal(undefined)

  private checklistService = inject(ChecklistService);
  private toastService = inject(NotificationService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private readonly _translate: TranslateService = inject(TranslateService);
  isView: boolean = true;

  constructor() {
    this.isView = this.route.snapshot.url.toString().includes("view");
  }

  saveEdit(event: {payload: any, toApprove: boolean}) {
    const payload = event.payload;
    const aprovalFlow = payload.checklistApproval.id;
    const checklistLocal = this.checklist();

    if (!payload.checklist || !payload.checklist.id) {
      console.error('Dados inválidos para atualização do checklist.');
      this.toastService.showError(this._translate.instant('checklist.cadastro.errors.invalidData'));
      return;
    }

    if (payload.checklist.templateName === undefined && checklistLocal?.templateName) {
      payload.checklist.templateName = checklistLocal.templateName;
    }

    const processedPayload = {
      ...payload,
      itensChecklist: payload.itensChecklist.map((item: any) => {
        const {id_item, ...rest} = item;
        return rest;
      }),
      checklistApproval: {
        id: aprovalFlow ? aprovalFlow : checklistLocal?.approvalFlows?.id,
      },
    };

    const request: Observable<any> = event.toApprove
      ?this.checklistService.updateAndSendChecklist(payload.checklist.id, processedPayload)
      :this.checklistService.updateChecklist(payload.checklist.id, processedPayload);

    request.subscribe({
      next: () => {
        this.toastService.showSuccess(this._translate.instant('checklist.checklistValidation.success.updated'));
        this.router.navigate(['/change-over-control/checklist/listagem']);
      },
      error: (error) => {
        console.error('Erro ao atualizar o checklist:', error);
        this.toastService.showError(this._translate.instant('checklist.checklistValidation.errors.saveChanges'));
      }
    });
  }
}
