import {Component, computed, inject, input, Signal} from '@angular/core';
import {MatCard} from '@angular/material/card';
import {MatIcon} from '@angular/material/icon';
import {StatusFormatPipe} from '../../shared/pipes/status-format-pipe';
import {DatePipe} from '@angular/common';
import {TranslatePipe} from '@ngx-translate/core';
import {Router} from '@angular/router';

export interface ApprovalPerson {
  name: string;
  status: 'pending' | 'approved' | 'rejected';
  validateAt?: string;
  responsibility: 'APPROVE' | 'OBSERVER';
  userRegistration: string;
}

@Component({
  selector: 'app-history-approval',
  imports: [
    MatCard,
    MatIcon,
    StatusFormatPipe,
    DatePipe,
    TranslatePipe
  ],
  templateUrl: './app-history-approval.html',
  styleUrl: './app-history-approval.scss',
})
export class HistoryApproval {

  private router = inject(Router);

  people = input.required<ApprovalPerson[]>();
  notApproved = input.required<boolean>();

  public approvers: Signal<ApprovalPerson[]> = computed(() => {

    return this.people().filter(
      person => person.responsibility === 'APPROVE'
    );
  });

  public observers: Signal<ApprovalPerson[]> = computed(() =>
    this.people().filter(person => person.responsibility === 'OBSERVER')
  );

  // ✅ REGRA DE VISIBILIDADE DA APROVAÇÃO
  public isApprovalVisible = computed(() => {
    const url = this.router.url;

    // rotas onde DEVE aparecer
    if (url.startsWith('/change-over-control/checklist/view/')) return true;
    if (url.startsWith('/change-over-control/checklist/validate/')) return true;

    // resto não aparece
    return false;
  });

  getStatusIcon(status: string): string {
    const iconMap = {
      pending: 'priority_high',
      approved: 'check',
      rejected: 'close'
    } as const;

    return iconMap[status as keyof typeof iconMap] || 'help';
  }

  getStatusIconClass(status: string): string {
    return `status-icon status-icon--${status}`;
  }
}
