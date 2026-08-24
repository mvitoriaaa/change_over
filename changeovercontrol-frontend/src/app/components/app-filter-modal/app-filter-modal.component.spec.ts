// import {ComponentFixture, TestBed, fakeAsync, tick} from '@angular/core/testing';
// import {MatDialogRef, MAT_DIALOG_DATA} from '@angular/material/dialog';
// import {BrowserAnimationsModule} from '@angular/platform-browser/animations';
// import {of, throwError} from 'rxjs';
// import {MatButtonToggleChange} from '@angular/material/button-toggle';
// import {AppFilterModalComponent, FilterPayload, SmtLine} from './app-filter-modal.component';
// import {WorkOrderService} from '../../services/work-order-service';
//
// describe('AppFilterModalComponent', () => {
//   let component: AppFilterModalComponent;
//   let fixture: ComponentFixture<AppFilterModalComponent>;
//   let mockDialogRef: jasmine.SpyObj<MatDialogRef<AppFilterModalComponent>>;
//   let mockWorkOrderService: jasmine.SpyObj<WorkOrderService>;
//   let mockDialogData: any;
//
//   const mockPartNumbers = [
//     {partNumber: 'PN001'},
//     {partNumber: 'PN002'},
//     {partNumber: 'PN003'}
//   ];
//
//   const mockSmtLines = [
//     {smtLine: 'SMT Line 1'},
//     {smtLine: 'SMT Line 2'},
//     {smtLine: 'SMT Line 3'}
//   ];
//
//   beforeEach(async () => {
//     mockDialogRef = jasmine.createSpyObj('MatDialogRef', ['close']);
//     mockWorkOrderService = jasmine.createSpyObj('WorkOrderService', ['getPartNumbers', 'getSmtLines']);
//     mockDialogData = {
//       currentFilters: null
//     };
//
//     await TestBed.configureTestingModule({
//       imports: [
//         AppFilterModalComponent,
//         BrowserAnimationsModule
//       ],
//       providers: [
//         {provide: MatDialogRef, useValue: mockDialogRef},
//         {provide: MAT_DIALOG_DATA, useValue: mockDialogData},
//         {provide: WorkOrderService, useValue: mockWorkOrderService}
//       ]
//     }).compileComponents();
//
//     mockWorkOrderService.getPartNumbers.and.returnValue(of(mockPartNumbers) as any);
//     mockWorkOrderService.getSmtLines.and.returnValue(of(mockSmtLines) as any);
//
//     fixture = TestBed.createComponent(AppFilterModalComponent);
//     component = fixture.componentInstance;
//   });
//
//   describe('Component Initialization', () => {
//     it('should create', () => {
//       expect(component).toBeTruthy();
//     });
//
//     it('should initialize with default values', () => {
//       expect(component.selectedPriorities()).toEqual([]);
//       expect(component.selectedPartNumbers()).toEqual([]);
//       expect(component.selectedSmtLines()).toEqual([]);
//       expect(component.selectedStatuses()).toEqual([]);
//       expect(component.isClosing).toBeFalse();
//     });
//
//     it('should load part numbers and smt lines on init', fakeAsync(() => {
//       component.ngOnInit();
//       tick(100);
//
//       expect(mockWorkOrderService.getPartNumbers).toHaveBeenCalled();
//       expect(mockWorkOrderService.getSmtLines).toHaveBeenCalled();
//       expect(component.partNumberOptions()).toEqual(['PN001', 'PN002', 'PN003']);
//       expect(component.smtLines().length).toBe(3);
//     }));
//   });
//
//   describe('Priority Selection', () => {
//     it('should handle priority selection', () => {
//       const priorities = [1, 2, 3];
//       component.onPrioritiesSelected(priorities);
//
//       expect(component.selectedPriorities()).toEqual(priorities);
//     });
//   });
//
//   describe('Status Selection', () => {
//     it('should add status when toggle is checked', () => {
//       const mockEvent = {
//         source: {checked: true}
//       } as MatButtonToggleChange;
//
//       component.onIndividualToggleStatus('Concluído', mockEvent);
//
//       expect(component.selectedStatuses()).toContain('Concluído');
//     });
//
//     it('should remove status when toggle is unchecked', () => {
//       component.selectedStatuses.set(['Concluído', 'Em Andamento']);
//       const mockEvent = {
//         source: {checked: false}
//       } as MatButtonToggleChange;
//
//       component.onIndividualToggleStatus('Concluído', mockEvent);
//
//       expect(component.selectedStatuses()).toEqual(['Em Andamento']);
//     });
//
//     it('should check if status is selected', () => {
//       component.selectedStatuses.set(['Concluído']);
//
//       expect(component.isStatusSelected('Concluído')).toBeTrue();
//       expect(component.isStatusSelected('Em Andamento')).toBeFalse();
//     });
//   });
//
//   describe('Part Numbers Selection', () => {
//     it('should handle part numbers change', () => {
//       const partNumbers = ['PN001', 'PN002'];
//       component.onPartNumbersChange(partNumbers);
//
//       expect(component.selectedPartNumbers()).toEqual(partNumbers);
//     });
//
//     it('should handle part numbers loading error', () => {
//       mockWorkOrderService.getPartNumbers.and.returnValue(throwError(() => new Error('Error')));
//
//       component.ngOnInit();
//
//       expect(component.partNumberOptions()).toEqual([]);
//     });
//   });
//
//   describe('SMT Lines Selection', () => {
//     it('should handle smt line change when checked', () => {
//       component.smtLines.set([
//         {id: '1', name: 'SMT Line 1', completed: false},
//         {id: '2', name: 'SMT Line 2', completed: false}
//       ]);
//
//       component.onSmtLinesChange('1', true);
//
//       const updatedLines = component.smtLines();
//       expect(updatedLines.find(line => line.id === '1')?.completed).toBeTrue();
//       expect(component.selectedSmtLines()).toContain('SMT Line 1');
//     });
//
//     it('should handle smt line change when unchecked', () => {
//       component.smtLines.set([
//         {id: '1', name: 'SMT Line 1', completed: true},
//         {id: '2', name: 'SMT Line 2', completed: false}
//       ]);
//       component.selectedSmtLines.set(['SMT Line 1']);
//
//       component.onSmtLinesChange('1', false);
//
//       const updatedLines = component.smtLines();
//       expect(updatedLines.find(line => line.id === '1')?.completed).toBeFalse();
//       expect(component.selectedSmtLines()).not.toContain('SMT Line 1');
//     });
//
//     it('should handle smt lines loading error', () => {
//       mockWorkOrderService.getSmtLines.and.returnValue(throwError(() => new Error('Error')));
//       spyOn(console, 'error');
//
//       component.loadSmtLines();
//
//       expect(console.error).toHaveBeenCalled();
//       expect(component.smtLines()[0].name).toBe('Error ao carregar');
//     });
//   });
//
//   describe('Date and Time Controls', () => {
//     it('should clear dates', () => {
//       const testDate = new Date('2024-01-01');
//       component.startDateControl.setValue(testDate);
//       component.endDateControl.setValue(testDate);
//
//       component.clearDates();
//
//       expect(component.startDateControl.value).toBeNull();
//       expect(component.endDateControl.value).toBeNull();
//     });
//
//     it('should clear start time', () => {
//       component.startTimeControl.setValue('10:30');
//
//       component.clearStartTime();
//
//       expect(component.startTimeControl.value).toBeNull();
//     });
//
//     it('should clear end time', () => {
//       component.endTimeControl.setValue('18:30');
//
//       component.clearEndTime();
//
//       expect(component.endTimeControl.value).toBeNull();
//     });
//   });
//
//   describe('Filter Detection', () => {
//     it('should detect when any filter is selected', () => {
//       expect(component.hasAnyFilterSelected()).toBeFalse();
//
//       component.selectedPriorities.set([1]);
//       expect(component.hasAnyFilterSelected()).toBeTrue();
//
//       component.selectedPriorities.set([]);
//       component.selectedStatuses.set(['Concluído']);
//       expect(component.hasAnyFilterSelected()).toBeTrue();
//
//       component.selectedStatuses.set([]);
//       component.startDateControl.setValue(new Date());
//       expect(component.hasAnyFilterSelected()).toBeTrue();
//
//       component.startDateControl.setValue(null);
//       component.startTimeControl.setValue('10:30');
//       expect(component.hasAnyFilterSelected()).toBeTrue();
//     });
//   });
//
//   describe('Apply Filters', () => {
//     it('should not apply filters when date range is invalid', () => {
//       spyOn<any>(component, 'isDateRangeValid').and.returnValue(false);
//       component.selectedPriorities.set([1]);
//
//       component.onApplyFilters();
//
//       expect(mockDialogRef.close).not.toHaveBeenCalled();
//     });
//   });
//
//   describe('Clear Filters', () => {
//     it('should clear all filters', () => {
//       component.selectedPriorities.set([1, 2]);
//       component.selectedStatuses.set(['Concluído']);
//       component.selectedPartNumbers.set(['PN001']);
//       component.selectedSmtLines.set(['SMT Line 1']);
//       component.startDateControl.setValue(new Date());
//       component.endDateControl.setValue(new Date());
//       component.smtLines.set([
//         {id: '1', name: 'SMT Line 1', completed: true}
//       ]);
//
//       component.onClearFilters();
//
//       expect(component.selectedPriorities()).toEqual([]);
//       expect(component.selectedStatuses()).toEqual([]);
//       expect(component.selectedPartNumbers()).toEqual([]);
//       expect(component.selectedSmtLines()).toEqual([]);
//       expect(component.startDateControl.value).toBeNull();
//       expect(component.endDateControl.value).toBeNull();
//       expect(component.smtLines()[0].completed).toBeFalse();
//     });
//   });
//
//   describe('Filter Restoration', () => {
//     it('should restore filters from dialog data', fakeAsync(() => {
//       const filters: FilterPayload = {
//         priorities: [1, 2],
//         statuses: ['COMPLETED', 'IN_PROGRESS'],
//         partNumbers: ['PN001'],
//         smtLines: ['SMT Line 1'],
//         startDate: '2024-01-01T08:00:00',
//         endDate: '2024-01-01T18:00:00'
//       };
//
//       mockDialogData.currentFilters = filters;
//
//       component.ngOnInit();
//       tick(100);
//
//       expect(component.selectedPriorities()).toEqual([1, 2]);
//       expect(component.selectedStatuses()).toEqual(['Concluído', 'Em Andamento']);
//       expect(component.selectedPartNumbers()).toEqual(['PN001']);
//       expect(component.startDateControl.value).toEqual(new Date('2024-01-01T08:00:00'));
//       expect(component.endDateControl.value).toEqual(new Date('2024-01-01T18:00:00'));
//     }));
//   });
//
//   describe('Modal Close', () => {
//     it('should close modal with result', fakeAsync(() => {
//       const result = {test: 'data'};
//
//       component.close(result);
//       tick(400);
//
//       expect(component.isClosing).toBeTrue();
//       expect(mockDialogRef.close).toHaveBeenCalledWith(result);
//     }));
//
//     it('should not close if already closing', () => {
//       component.isClosing = true;
//
//       component.close();
//
//       expect(mockDialogRef.close).not.toHaveBeenCalled();
//     });
//   });
//
//   describe('Status Mapping', () => {
//     it('should map frontend status to backend correctly', () => {
//       component.selectedStatuses.set(['Concluído', 'Em Andamento', 'Reprovado', 'Cancelado']);
//
//       component.onApplyFilters();
//
//     });
//   });
//
//
//   describe('Template Integration', () => {
//     beforeEach(fakeAsync(() => {
//       mockWorkOrderService.getPartNumbers.and.returnValue(of([]));
//       mockWorkOrderService.getSmtLines.and.returnValue(of([]));
//
//       component.ngOnInit();
//       tick(100);
//       fixture.detectChanges();
//     }));
//
//     it('should render title correctly', () => {
//       const titleElement = fixture.nativeElement.querySelector('app-title');
//       expect(titleElement).toBeTruthy();
//     });
//
//     it('should render close button', () => {
//       const closeButton = fixture.nativeElement.querySelector('.close-button');
//       expect(closeButton).toBeTruthy();
//     });
//
//     it('should render status buttons', () => {
//       const statusButtons = fixture.nativeElement.querySelectorAll('.status-button');
//       expect(statusButtons.length).toBe(4);
//     });
//
//     it('should render date picker', () => {
//       const datePicker = fixture.nativeElement.querySelector('mat-date-range-picker');
//       expect(datePicker).toBeTruthy();
//     });
//
//     it('should render time pickers', () => {
//       const timePickers = fixture.nativeElement.querySelectorAll('ngx-mat-timepicker');
//       expect(timePickers.length).toBe(2);
//     });
//
//     it('should render action buttons', () => {
//       const actionButtons = fixture.nativeElement.querySelectorAll('.action-buttons button');
//       expect(actionButtons.length).toBe(2);
//     });
//
//     it('should disable apply and clear buttons when no filters are selected', () => {
//       const applyButton = fixture.nativeElement.querySelector('.apply-button');
//       const clearButton = fixture.nativeElement.querySelector('.clear-button');
//
//       expect(applyButton.disabled).toBeTrue();
//       expect(clearButton.disabled).toBeTrue();
//     });
//
//     it('should enable buttons when filters are selected', () => {
//       component.selectedPriorities.set([1]);
//       fixture.detectChanges();
//
//       const applyButton = fixture.nativeElement.querySelector('.apply-button');
//       const clearButton = fixture.nativeElement.querySelector('.clear-button');
//
//       expect(applyButton.disabled).toBeFalse();
//       expect(clearButton.disabled).toBeFalse();
//     });
//
//     it('should call close when close button is clicked', () => {
//       spyOn(component, 'close');
//
//       const closeButton = fixture.nativeElement.querySelector('.close-button');
//       closeButton.click();
//
//       expect(component.close).toHaveBeenCalled();
//     });
//   });
//
//   describe('Edge Cases', () => {
//     it('should handle empty part numbers response', () => {
//       mockWorkOrderService.getPartNumbers.and.returnValue(of([]));
//
//       component.ngOnInit();
//
//       expect(component.partNumberOptions()).toEqual([]);
//     });
//
//     it('should handle malformed part numbers data', () => {
//       const malformedData = [
//         {code: 'CODE001'},
//         {name: 'NAME001'},
//         {number: 'NUM001'},
//         'STRING_ITEM'
//       ];
//       mockWorkOrderService.getPartNumbers.and.returnValue(of(malformedData) as any);
//
//       component.ngOnInit();
//
//       expect(component.partNumberOptions()).toEqual(['CODE001', 'NAME001', 'NUM001', 'STRING_ITEM']);
//     });
//
//   });
//
//   describe('Button Click Events', () => {
//     beforeEach(fakeAsync(() => {
//       mockWorkOrderService.getPartNumbers.and.returnValue(of([]));
//       mockWorkOrderService.getSmtLines.and.returnValue(of([]));
//       component.ngOnInit();
//       tick(100);
//       fixture.detectChanges();
//     }));
//
//     it('should call onApplyFilters when apply button is clicked', () => {
//       spyOn(component, 'onApplyFilters');
//       component.selectedPriorities.set([1]);
//       fixture.detectChanges();
//
//       const applyButton = fixture.nativeElement.querySelector('.apply-button');
//       applyButton.click();
//
//       expect(component.onApplyFilters).toHaveBeenCalled();
//     });
//
//     it('should call onClearFilters when clear button is clicked', () => {
//       spyOn(component, 'onClearFilters');
//       component.selectedPriorities.set([1]);
//       fixture.detectChanges();
//
//       const clearButton = fixture.nativeElement.querySelector('.clear-button');
//       clearButton.click();
//
//       expect(component.onClearFilters).toHaveBeenCalled();
//     });
//   });
// });
