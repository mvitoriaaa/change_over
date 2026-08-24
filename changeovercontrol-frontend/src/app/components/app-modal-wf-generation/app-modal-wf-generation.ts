import {Component, inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogClose, MatDialogRef} from '@angular/material/dialog';
import {TranslateService} from '@ngx-translate/core';
import {AppButtonComponent} from '../app-button/app-button.component';
import {WfGenerateRequest, WfService} from '../../services/wf-service';
import {NotificationService} from '../../services/notification-service';

@Component({
  selector: 'app-app-modal-wf-generation',
  imports: [
    AppButtonComponent,
    MatDialogClose,
  ],
  templateUrl: './app-modal-wf-generation.html',
  styleUrl: './app-modal-wf-generation.scss',
})
export class AppModalWfGeneration{

  readonly data = inject<WfGenerateRequest>(MAT_DIALOG_DATA);
  private dialogRef = inject(MatDialogRef<AppModalWfGeneration>);
  private _wfService = inject(WfService);
  private toastService = inject(NotificationService);
  private translate = inject(TranslateService);


  confirm(){
      this._wfService.generateWf(this.data)
        .subscribe({
        next: (response) => {
          const successMessage = this.translate.instant('toast.wf_generated_success');
          this.toastService.showSuccess(successMessage);
          this.dialogRef.close(true);
        },
        error: (error) => {
          const errorMessage = this.getErrorMessage(error);
          this.toastService.showError(errorMessage);
        }
      });
  }

  private getErrorMessage(error: any): string {
    const backendMessage = error.error?.message || '';

    if (backendMessage.includes('No Feeder List found for this part number')) {
      return this.translate.instant('toast.wf_error_no_feeder_list');
    }
    if (backendMessage.includes('Feeder List is not linked with last B.O.M')) {
      return this.translate.instant('toast.wf_error_no_linked_bom');
    }
    return backendMessage || this.translate.instant('toast.wf_error_unknown');
  }

  protected readonly close = close;
}
