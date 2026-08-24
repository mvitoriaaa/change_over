import {Component, inject} from '@angular/core';
import {MatDialogRef, MatDialogTitle} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatButtonModule} from '@angular/material/button';
import {FormsModule} from '@angular/forms';
import {AppButtonComponent} from '../app-button/app-button.component';

@Component({
  selector: 'app-modal-montagem',
  standalone: true,
  imports: [
    MatDialogTitle,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    FormsModule,
    AppButtonComponent
  ],
  templateUrl: "app-modal-montagem.html",
  styleUrls: ["app-modal-montagem.scss"]
})
export class AppModalMontagem {
  private dialogRef = inject(MatDialogRef<AppModalMontagem>);
  percentage: number | null = null;

  isValid(): boolean {
    return this.percentage !== null &&
      this.percentage >= 0 &&
      this.percentage <= 100;
  }

  onConfirm(): void {
    if (this.isValid()) {
      this.dialogRef.close(this.percentage);
    }
  }

  onCancel(): void {
    this.dialogRef.close(null);
  }
}
