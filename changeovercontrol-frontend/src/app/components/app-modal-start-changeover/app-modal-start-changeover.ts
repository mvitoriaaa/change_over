import {Component, Inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {AppButtonComponent} from '../app-button/app-button.component';
import {FlowService} from '../../services/flow-service';
import {GenericDropdownComponent} from '../../shared/filter/generic-dropdown/generic-dropdown';
import {TranslatePipe} from '@ngx-translate/core';

export interface StartChecklistOption {
  id: number;
  label: string;
}

export interface StartFlowOption {
  id: number;
  title: string;
}

export interface StartChangeOverDialogData {
  checklists: StartChecklistOption[];
  flows: StartFlowOption[];
}

export type ChecklistOperationType = 'Single' | 'Double';

export interface ChecklistOperationTypeOption {
  value: ChecklistOperationType;
  label: string;
}

export interface StartChangeOverDialogResult {
  checklistId: number;
  flowId: number | null;
  type: ChecklistOperationType;
}

interface FlowPersonItem {
  name: string;
}

@Component({
  selector: 'app-modal-start-changeover',
  standalone: true,
  imports: [
    FormsModule,
    MatDialogContent,
    MatDialogActions,
    MatIconModule,
    AppButtonComponent,
    GenericDropdownComponent,
    TranslatePipe,
  ],
  templateUrl: './app-modal-start-changeover.html',
  styleUrl: './app-modal-start-changeover.scss'
})
export class AppModalStartChangeover {
  selectedChecklistId: number | null = null;
  selectedFlowId: number | null = null;
  selectedType: ChecklistOperationType | null = null;
  flowPeople: FlowPersonItem[] = [];

  readonly typeOptions: ChecklistOperationTypeOption[] = [
    {value: 'Single', label: 'Single'},
    {value: 'Double', label: 'Double'},
  ];

  constructor(
    private readonly flowService: FlowService,
    public dialogRef: MatDialogRef<AppModalStartChangeover>,
    @Inject(MAT_DIALOG_DATA) public data: StartChangeOverDialogData
  ) {}

  onFlowIdChange(flowId: number | null): void {
    if (!flowId) {
      this.flowPeople = [];
      return;
    }

    this.flowService.getFlowById(flowId).subscribe({
      next: (flow) => {
        const registrations = flow.registration ?? [];
        this.flowPeople = registrations
          .map((registration: any) => {

            const fullName = registration?.user?.fullName?.trim();
            const registrationNumber = registration?.user?.registrationNumber?.trim();

            return {
              name: fullName && fullName !== ''
                ? fullName
                : (registrationNumber || '-')
            };
          })
          .filter((person: FlowPersonItem) => person.name !== '-');
      },
      error: (error) => {
        console.error('erro ao carregar fluxo', error);
        this.flowPeople = [];
      }
    });
  }
  onCancel(): void {
    this.dialogRef.close();
  }

  onConfirm(): void {
    if (!this.selectedChecklistId || !this.selectedType) {
      return;
    }

    const result: StartChangeOverDialogResult = {
      checklistId: this.selectedChecklistId,
      flowId: this.selectedFlowId,
      type: this.selectedType
    };

    this.dialogRef.close(result);
  }

  isConfirmDisabled(): boolean {
    return !this.selectedChecklistId || !this.selectedType;
  }
}
