import {Component, inject, OnInit} from '@angular/core';
import {MatIconButton} from "@angular/material/button";
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogRef} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {AppButtonComponent} from '../app-button/app-button.component';
import {FormsModule} from '@angular/forms';
import {MatHint, MatInput, MatLabel} from '@angular/material/input';
import {MatFormFieldModule} from '@angular/material/form-field';
import {ChecklistItemCommentResponse, ChecklistService} from '../../services/checklist/checklist-service';

@Component({
  selector: 'app-app-modal-checklist-comments',
  imports: [
    MatIconButton,
    MatIconModule,
    MatDialogActions,
    AppButtonComponent,
    FormsModule,
    MatFormFieldModule,
    MatHint,
    MatInput,
    MatLabel
  ],
  templateUrl: './app-modal-checklist-comments.html',
  styleUrl: './app-modal-checklist-comments.scss',
})
export class AppModalChecklistComments implements OnInit {

  protected readonly data = inject(MAT_DIALOG_DATA) as { id_item: number; viewOnly?: boolean; isApproved?: boolean };
  private readonly checklistService = inject(ChecklistService);

  comments: ChecklistItemCommentResponse[] = [];
  commentText = '';

  constructor(
    private dialogRef: MatDialogRef<AppModalChecklistComments>
  ) {
  }

  ngOnInit(): void {
    this.loadComments();
  }

  loadComments(): void {
    this.checklistService.getChecklistItemComments(this.data.id_item).subscribe({
      next: (comments) => this.comments = comments,
      error: (err) => console.error('Erro ao carregar comentários:', err)
    });
  }

  addComment(): void {
    const text = this.commentText.trim();
    if (!text || text.length < 5) return;

    this.checklistService.addChecklistItemComment(this.data.id_item, text).subscribe({
      next: (comment) => {
        this.comments.push(comment);
        this.commentText = '';
      },
      error: (err) => console.error('Erro ao adicionar comentário:', err)
    });
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  textNotFound(): string {
    return 'Nenhum comentário cadastrado';
  }
}
