import {Component, Inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef} from "@angular/material/dialog";
import {MatIconButton} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {AppButtonComponent} from '../../../components/app-button/app-button.component';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'app-totem-checklist-ocurrence',
  imports: [
    MatIconButton,
    MatIconModule,
    AppButtonComponent,
    MatDialogActions,
    MatDialogContent,
    MatFormFieldModule,
    MatInputModule,
    ReactiveFormsModule,
    TranslatePipe
  ],
  templateUrl: './totem-checklist-ocurrence.html',
  styleUrl: './totem-checklist-ocurrence.scss',
})
export class TotemChecklistOcurrence {

  form: FormGroup;

  constructor(
    private dialogRef: MatDialogRef<TotemChecklistOcurrence>,
    @Inject(MAT_DIALOG_DATA) public data: { index?: number },
    private fb: FormBuilder,
  ) {
    this.form = this.fb.group({
      technique: [null as boolean | null, Validators.required],
      problem: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(100)]],
      solution: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(100)]],
    });
  }

  selectTechnique(value: boolean): void {
    this.form.get('technique')?.setValue(value);
    this.form.get('technique')?.markAsTouched();
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  save(): void {
    if (this.form.valid) {
      this.dialogRef.close(this.form.value);
    }
  }
}

