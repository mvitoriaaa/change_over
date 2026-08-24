import {
  AfterViewInit,
  Component,
  computed,
  ContentChildren,
  inject,
  input,
  output,
  QueryList,
  signal,
  WritableSignal
} from '@angular/core';
import {CommonModule, NgClass} from '@angular/common';
import {MatTableModule} from '@angular/material/table';
import {MatPaginatorIntl, MatPaginatorModule, PageEvent} from '@angular/material/paginator';
import {MatIconModule} from '@angular/material/icon';
import {MatInputModule} from '@angular/material/input';
import {MatSelectChange, MatSelectModule} from '@angular/material/select';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatButtonModule} from '@angular/material/button';
import {MatMenuModule} from '@angular/material/menu';
import {AppStatusToastComponent} from '../app-status-toast/app-status-toast.component';
import {CustomPaginatorIntlService} from '../../services/custom-paginator-intl.service';
import {MatTooltipModule} from '@angular/material/tooltip';
import {MatDividerModule} from '@angular/material/divider';
import {Status} from '../../shared/enums/status';
import {ProgressBar} from 'primeng/progressbar';
import {MatProgressSpinnerModule} from '@angular/material/progress-spinner';
import {MatSlideToggleModule} from '@angular/material/slide-toggle';
import {ChecklistService} from '../../services/checklist/checklist-service';
import {Router} from '@angular/router';
import {ActionButtons, CustomCell} from './app-table-directives';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {LangService} from '../../services/lang-service';
import {ReactiveDatePipe} from '../../shared/pipes/reactive-date-pipe';
import {MinutesToTimePipe} from '../../shared/pipes/minutes-to-time-pipe';
import {MatDialog} from '@angular/material/dialog';
import {AppConfirmDialog} from '../app-confirm-dialog/app-confirm-dialog';
import {NotificationService} from '../../services/notification-service';


export interface TableColumn {
  key: string;
  label: string;
  type?: 'text'
    | 'no-edited'
    | 'status'
    | 'date'
    | 'action'
    | 'checklist'
    | 'priority'
    | 'boolean'
    | typeof Status
    | 'icon-check-circle'
    | 'percentage'
    | 'progress-bar'
    | 'time'
    | 'date-time'
    | 'delivery';

  width?: string;
  sortable?: boolean;
  align?: 'left' | 'center' | 'right';
}

export interface TableData {
  [key: string]: any;
}

interface ChecklistTableData extends TableData {
  id: number;
  enable: boolean;
}

interface Priority {
  value: number;
  viewValue: string;
}

@Component({
  selector: 'app-table',
  standalone: true,
  imports: [
    CommonModule, MatTableModule, MatPaginatorModule, MatIconModule, MatButtonModule,
    MatFormFieldModule, MatSelectModule, MatInputModule, NgClass,
    MatMenuModule, MatTooltipModule, MatDividerModule,
    MatProgressSpinnerModule, AppStatusToastComponent, ProgressBar, MatSlideToggleModule, TranslatePipe, ReactiveDatePipe, MinutesToTimePipe
  ],
  templateUrl: './app-table.component.html',
  styleUrls: ['./app-table.component.scss'],
  providers: [{provide: MatPaginatorIntl, useClass: CustomPaginatorIntlService}]
})
export class AppTableComponent implements AfterViewInit {
  lang = inject(LangService);

  constructor(private checklistService: ChecklistService, private router: Router, private dialog: MatDialog, private toastService: NotificationService) {
  }

  textNotFound = input("Sem resultados encontrados.");
  showMessage = input(true);
  isReadOnly = input(false);
  isEditable = input(false);

  columns = input.required<TableColumn[]>();
  data = input.required<TableData[]>();
  length = input(0);
  pageSize = input(10);
  pageIndex = input(0);
  pageSizeOptions = input([5, 10, 25, 50]);
  showPagination = input(true);
  activeSort = input<{ [key: string]: string | null }>();
  icon = input<{ [key: string]: string | null }>()

  rowClassFunction = input<((row: TableData) => string) | null>(null);
  @ContentChildren(ActionButtons) actionButtons!: QueryList<ActionButtons>;
  actionButtonsDict: WritableSignal<{ [key: string]: ActionButtons }> = signal({});
  @ContentChildren(CustomCell) customCells!: QueryList<CustomCell>;
  customCellsDict: WritableSignal<{ [key: string]: CustomCell }> = signal({});

  actionClick = output<{ action: string, row: TableData }>();
  checklistActionClick = output<{ action: string, row: ChecklistTableData }>();
  statusToggle = output<{ row: ChecklistTableData, checked: boolean }>();

  pageChange = output<PageEvent>();
  priorityChange = output<{ row: TableData, newPriority: number }>();
  sortChange = output<{ key: string, direction: string }>();
  private translate = inject(TranslateService);
  private langService = inject(LangService);
  clearSortText = computed(() => {
    this.langService.currentLanguage();

    return this.translate.instant('table.sort.clear');
  });

  numericSortOptions = computed(() => {
    this.langService.currentLanguage();
    return [
      {value: 'desc', viewValue: this.translate.instant('table.sort.numericDesc')},
      {value: 'asc', viewValue: this.translate.instant('table.sort.numericAsc')}
    ];
  });

  dateSortOptions = computed(() => {
    this.langService.currentLanguage();

    return [
      {value: 'desc', viewValue: this.translate.instant('table.sort.dateDesc')},
      {value: 'asc', viewValue: this.translate.instant('table.sort.dateAsc')}
    ];
  });

  dateTimeFormat = computed(() =>
    this.langService.currentLanguage() === 'pt'
      ? "dd/MM/yyyy 'às' HH'h'mm'"
      : "MM/dd/yyyy 'at' HH'h'mm'"
  );

  priorities: Priority[] = [
    {value: 1, viewValue: '1'}, {value: 2, viewValue: '2'},
    {value: 3, viewValue: '3'}, {value: 4, viewValue: '4'},
    {value: 5, viewValue: '5'}, {value: 6, viewValue: '6'},
    {value: 7, viewValue: '7'}, {value: 8, viewValue: '8'},
    {value: 9, viewValue: '9'},
  ];

  displayedColumns = computed(() => this.columns().map(col => col.key));

  public tableWrapperHeight = computed(() => {
    const pageSize = this.pageSize();
    const currentDataLength = this.data().length;
    const headerHeight = 56;
    const rowHeight = 52;
    if (pageSize <= 10) {
      return 'auto';
    }
    const rowsToCalculate = Math.min(currentDataLength, 10);
    const calculatedHeight = headerHeight + (rowsToCalculate * rowHeight);
    return `${calculatedHeight}px`;
  });

  ngAfterViewInit() {
    const auxDict: { [key: string]: ActionButtons } = {};
    this.actionButtons.forEach(buttons => {
      auxDict[buttons.columnKey()] = buttons;
    });
    this.actionButtonsDict.set(auxDict);
    const auxCustomCellsDict: { [key: string]: CustomCell } = {};
    this.customCells.forEach(cell => {
      auxCustomCellsDict[cell.columnKey()] = cell;
    });
    this.customCellsDict.set(auxCustomCellsDict);
  }

  isStatusCancelled(row: any): boolean {
    return row.status === 'CANCELLED';
  }

  getPriorityClass(priorityValue: number | null): string {
    if (priorityValue === null || priorityValue === undefined) return '';
    return `priority-${priorityValue}`;
  }

  getRowClass(row: TableData): string {
    const classFunction = this.rowClassFunction();
    return classFunction ? classFunction(row) : '';
  }


  onPriorityChange(event: MatSelectChange, row: TableData): void {
    this.priorityChange.emit({row: row, newPriority: event.value});
  }

  onActionClick(action: string, row: TableData): void {
    this.actionClick.emit({action, row});
  }

  onStatusToggle(row: ChecklistTableData, checked: boolean) {
    this.statusToggle.emit({row, checked});
  }

  onPageChange(event: PageEvent): void {
    this.pageChange.emit(event);
  }

  onSortChange(key: string, direction: string): void {
    this.sortChange.emit({key: key, direction: direction});
  }

  onVisibilityChecklist(action: string, row: TableData): void {
    this.checklistActionClick.emit({
      action,
      row: row as ChecklistTableData
    });
  }

  onDuplicateChecklist(row: TableData): void {
    const dialogRef = this.dialog.open(AppConfirmDialog, {
      panelClass: 'confirm-dialog',
    });

    dialogRef.afterClosed().subscribe((confirmed: boolean) => {
      if (!confirmed) return;

      this.checklistService.duplicateChecklist(row['id']).subscribe({
        next: (duplicatedChecklist: any) => {
          const duplicatedId = duplicatedChecklist.id;
          duplicatedChecklist.partNumber = '';
          duplicatedChecklist.lineSmtName = '';
          duplicatedChecklist.type = '';
          this.router.navigate([
            `/change-over-control/checklist/edit/${duplicatedId}`
          ], {
            state: {checklist: duplicatedChecklist},
            queryParams: {duplicated: 'true'}
          });
        },
        error: (error: any) => {
          const errorMessage = error?.error?.message || this.translate.instant('checklist.listagem.errorDuplicate');
          this.toastService.showError(errorMessage);
        }
      });
    });
  }

  getIconMaterialColor(row: any): string {
    if (row.enable === false) {
      return 'gray';
    }

    switch (row.status) {
      case 'APPROVED':
        return 'green';
      case 'PENDING':
        return 'orange';
      case 'REJECTED':
        return 'red';
      default:
        return '#666';
    }
  }


  protected readonly Status = Status;
  protected readonly Math = Math;
}
