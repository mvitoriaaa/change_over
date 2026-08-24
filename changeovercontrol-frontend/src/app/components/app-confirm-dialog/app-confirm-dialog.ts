import {Component, inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';
import {AppButtonComponent} from '../app-button/app-button.component';
import {TranslatePipe} from '@ngx-translate/core';

export interface ConfirmDialogData {
  title?: string;
  confirmText?: string;
  cancelText?: string;
}

@Component({
  selector: 'app-confirm-dialog',
  imports: [AppButtonComponent, TranslatePipe],
  templateUrl: './app-confirm-dialog.html',
  styleUrl: './app-confirm-dialog.scss',
})
export class AppConfirmDialog {
  private readonly dialogRef = inject(MatDialogRef<AppConfirmDialog>);
  readonly data: ConfirmDialogData = inject(MAT_DIALOG_DATA, { optional: true }) ?? {};

  get title(): string {
    return this.data.title ?? 'dialog.msg';
  }

  get confirmText(): string {
    return this.data.confirmText ?? 'dialog.yes';
  }

  get cancelText(): string {
    return this.data.cancelText ?? 'dialog.no';
  }

  confirm(): void {
    this.dialogRef.close(true);
  }

  cancel(): void {
    this.dialogRef.close(false);
  }
}
