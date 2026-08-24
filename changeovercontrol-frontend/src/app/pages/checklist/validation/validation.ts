import {Component, inject, OnInit, signal, WritableSignal} from '@angular/core';
import {Cadastro} from '../cadastro/cadastro';
import {ActivatedRoute, Router} from '@angular/router';
import {ChecklistDetails, ChecklistService, ValidateChecklist} from '../../../services/checklist/checklist-service';
import {NotificationService} from '../../../services/notification-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

@Component({
  selector: 'app-validation',
  imports: [
    Cadastro,
    TranslatePipe,
  ],
  templateUrl: './validation.html',
  styleUrl: './validation.scss',
})
export class Validation implements OnInit {
  checklist: WritableSignal<ChecklistDetails | undefined> = signal(undefined)

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const navState = this.router.getCurrentNavigation()?.extras.state as {
        checklist?: ChecklistDetails,
        mode?: 'view' | 'edit'
      };

      if (navState?.checklist) {
        this.checklist.set(navState.checklist);
        this.isView = navState.mode === 'view';
      } else {
        const idParam = params.get('id');
        if (idParam) {
          const id = Number(idParam);
          this.checklistService.getChecklistById(id).subscribe({
            next: (checklist) => {
              this.checklist.set(checklist);
            },
            error: (error) => {
              console.error('Erro ao buscar checklist pelo id:', error);
              this.toastService.showError(this._translate.instant('checklist.checklistValidation.errors.loadChecklist'));
            }
          });
        } else {
          this.toastService.showError(this._translate.instant('checklist.checklistValidation.errors.checklistNotFound'));
        }
      }
    });
  }

  isView: boolean = true;
  private route = inject(ActivatedRoute);
  private checklistService = inject(ChecklistService);
  private toastService = inject(NotificationService);
  private router = inject(Router);
  private readonly _translate: TranslateService = inject(TranslateService);
  hasFormChanges: boolean = false;

  constructor() {
    this.isView = this.route.snapshot.url.toString().includes("view");
  }
  onFormChanged(changed: boolean): void {
    this.hasFormChanges = changed;
  }

  saveEdit(event: {payload: any, toApprove: boolean}) {
    const payload = event.payload;
    const aprovalFlow = payload.checklistApproval.id;
    const processedPayload = {
      ...payload,
      itensChecklist: payload.itensChecklist.map((item: any) => {
        const { id, id_item, ...rest } = item;
        return rest;
      }),
      checklistApproval: {
        id: aprovalFlow ? aprovalFlow : this.checklist()?.approvalFlows?.id,
      },
    };

    const validationPayload: ValidateChecklist = {
      idChecklist: payload.checklist.id,
      status: payload.checklist.status,
      comment: payload.checklist.comment || ''
    };

    this.checklistService.validateChecklist(validationPayload).subscribe({
      next: () => {
        if (this.hasFormChanges) {
          this.checklistService.updateChecklist(payload.checklist.id, processedPayload
          ).subscribe({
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
       if(validationPayload.status == "APPROVED"){
        this.toastService.showSuccess(this._translate.instant('checklist.checklistValidation.success.analyzed'));
       }else {
         this.toastService.showSuccess(this._translate.instant('checklist.checklistValidation.success.analyzed'));
       }
        this.router.navigate(['/change-over-control/checklist/listagem']);
      },
      error: (error) => {
        this.toastService.showError(`${error.error.message}`);
        this.router.navigate(['/change-over-control/checklist/listagem']);
      }
    });



  }
}
