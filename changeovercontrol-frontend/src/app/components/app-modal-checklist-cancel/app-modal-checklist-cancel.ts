import {Component} from '@angular/core';
import {MatDialogActions, MatDialogRef, MatDialogTitle} from "@angular/material/dialog";
import {AppButtonComponent} from '../app-button/app-button.component';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {MatOptionModule} from '@angular/material/core';
import {MatSelectModule} from '@angular/material/select';

@Component({
  selector: 'app-app-modal-checklist-cancel',
  imports: [
    MatFormFieldModule,
    MatInputModule,
    FormsModule,
    MatButtonModule,
    MatDialogActions,
    AppButtonComponent,
    MatOptionModule,
    MatSelectModule,
    MatDialogTitle
  ],
  templateUrl: './app-modal-checklist-cancel.html',
  styleUrl: './app-modal-checklist-cancel.scss',
})
export class AppModalChecklistCancel {
  constructor(private dialogRef: MatDialogRef<AppModalChecklistCancel>) {}

  confirm(): void {
    this.dialogRef.close('confirm');
  }

  cancel(): void {
    this.dialogRef.close('cancel');
  }

}
