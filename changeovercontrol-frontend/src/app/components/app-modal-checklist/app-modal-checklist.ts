import {ChangeDetectionStrategy, Component, Inject, inject, model, OnInit, signal} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialog, MatDialogActions, MatDialogRef, MatDialogTitle} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {FormsModule} from '@angular/forms';
import {MatButtonModule} from '@angular/material/button';
import {AppButtonComponent} from '../app-button/app-button.component';
import {MatOptionModule} from '@angular/material/core';
import {MatSelectModule} from '@angular/material/select';
import {Router} from '@angular/router';
import {ChecklistService, PartNumber} from '../../services/checklist/checklist-service';
import {NgForOf} from '@angular/common';

@Component({
  selector: 'app-modal-checklist',
  imports: [MatFormFieldModule, MatInputModule, FormsModule, MatButtonModule, MatDialogActions, AppButtonComponent, MatOptionModule, MatSelectModule, MatDialogTitle, NgForOf],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app-modal-checklist.html',
  styleUrl: './app-modal-checklist.scss'
})
export class AppModalChecklist implements OnInit {

  isNewChecklist: boolean = true;
  partNumbers: PartNumber[] = [];

  ngOnInit(): void {
    this.loadPartNumbers();
  }

  constructor(
    private router: Router,
    private dialogRef: MatDialogRef<AppModalChecklist>,
    private checklistService: ChecklistService,
    @Inject(MAT_DIALOG_DATA) public data: { isNewChecklist: boolean }
  ) {
    if (data?.isNewChecklist !== undefined) {
      this.isNewChecklist = data.isNewChecklist;
    }
  }

  readonly animal = signal('');
  readonly name = model('');
  readonly dialog = inject(MatDialog);

  navigateToCadastro(): void {
    this.router.navigate(['/change-over-control/checklist/cadastro']);
    this.closeModal();
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  openChecklistModal(isNewChecklist: boolean): void {
    this.dialog.open(AppModalChecklist, {
      width: '400px',
      data: { isNewChecklist },
    });
    this.closeModal();
  }

  private loadPartNumbers(): void {
    this.checklistService.getAllPartNumbers().subscribe({
      next: (data: PartNumber[]) => {
        this.partNumbers = data;
      },
      error: (error) => {
        console.error('Erro ao carregar Part Numbers:', error);
      },
    });
  }

}
