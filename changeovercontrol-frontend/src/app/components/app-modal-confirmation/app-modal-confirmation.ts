import {Component, Inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef, MatDialogTitle} from '@angular/material/dialog'
import {AppButtonComponent} from '../app-button/app-button.component';
import {TranslatePipe} from '@ngx-translate/core';

export interface ConfirmationDialogData {
  title: string;
  content: string;
}


@Component({
  selector: 'app-app-modal-confirmation',
  imports: [
    MatDialogActions,
    MatDialogTitle,
    AppButtonComponent,
    TranslatePipe,
  ],
  templateUrl: './app-modal-confirmation.html',
  styleUrl: './app-modal-confirmation.scss',
})
export class AppModalConfirmation {
  constructor(
    public dialogRef: MatDialogRef<AppModalConfirmation>,
    @Inject(MAT_DIALOG_DATA) public data: ConfirmationDialogData
  ) {
  }

  onConfirm(): void {
    this.dialogRef.close(true);
  }

  onCancel(): void {
    this.dialogRef.close(false);
  }
}
