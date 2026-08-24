import {ComponentFixture, TestBed} from '@angular/core/testing';
import {PageEvent} from '@angular/material/paginator';
import {AppTableComponent, TableColumn, TableData} from './app-table.component';
import {MatSelect, MatSelectChange} from '@angular/material/select';

describe('AppTableComponent', () => {
  let component: AppTableComponent;
  let fixture: ComponentFixture<AppTableComponent>;

  const mockColumns: TableColumn[] = [
    { key: 'workOrder', label: 'Work Order' },
    { key: 'partNumber', label: 'Part Number' },
    { key: 'actions', label: 'Ações' }
  ];

  const mockData: TableData[] = [
    { workOrder: 'WO-001', partNumber: 'PN-123', priority: 1 },
    { workOrder: 'WO-002', partNumber: 'PN-456', priority: 3 },
    { workOrder: 'WO-003', partNumber: 'PN-789', priority: 5 },
    { workOrder: 'WO-004', partNumber: 'PN-101', priority: 2 },
    { workOrder: 'WO-005', partNumber: 'PN-112', priority: 4 },
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppTableComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(AppTableComponent);
    component = fixture.componentInstance;

    fixture.componentRef.setInput('columns', mockColumns);
    fixture.componentRef.setInput('data', []);
    fixture.componentRef.setInput('length', 0);
  });

  describe('Component Initialization', () => {
    it('should create the component', () => {
      fixture.detectChanges();
      expect(component).toBeTruthy();
    });

    it('should initialize with correct default input values', () => {
      fixture.detectChanges();
      expect(component.pageSize()).toBe(10);
      expect(component.showPagination()).toBe(true);
      expect(component.length()).toBe(0);
      expect(component.pageIndex()).toBe(0);
      expect(component.data()).toEqual([]);
    });
  });

  describe('Event Handling', () => {
    it('should emit actionClick event with correct data', () => {
      spyOn(component.actionClick, 'emit');
      const testRow = mockData[0];
      component.onActionClick('view', testRow);
      expect(component.actionClick.emit).toHaveBeenCalledWith({ action: 'view', row: testRow });
    });

    it('should emit pageChange event without changing its own state', () => {
      spyOn(component.pageChange, 'emit');
      const pageEvent: PageEvent = { pageIndex: 1, pageSize: 10, length: 30 };

      component.onPageChange(pageEvent);

      expect(component.pageChange.emit).toHaveBeenCalledWith(pageEvent);
    });
  });

  describe('Input Reactivity', () => {
    it('should update displayedColumns when columns input changes', () => {
      const expectedKeys = ['workOrder', 'partNumber', 'actions'];
      fixture.detectChanges();
      expect(component.displayedColumns()).toEqual(expectedKeys);
    });

    it('should reflect changes in data and length inputs', () => {
      fixture.detectChanges();
      expect(component.length()).toBe(0);
      expect(component.data()).toEqual([]);

      fixture.componentRef.setInput('data', mockData);
      fixture.componentRef.setInput('length', mockData.length);
      fixture.detectChanges();

      expect(component.length()).toBe(5);
      expect(component.data()).toEqual(mockData);
    });
  });

  describe('Rendering Data based on Inputs', () => {
    it('should render the data provided in the data input', () => {
      const paginatedData = mockData.slice(0, 2);
      fixture.componentRef.setInput('data', paginatedData);
      fixture.componentRef.setInput('length', mockData.length);
      fixture.componentRef.setInput('pageSize', 2);
      fixture.detectChanges();

      expect(component.data().length).toBe(2);
      expect(component.data()).toEqual(paginatedData);
      expect(component.data()[0]['workOrder']).toBe('WO-001');
    });
  });

  describe('Priority Methods', () => {
    it('should return correct CSS class for a given priority', () => {
      expect(component.getPriorityClass(1)).toBe('priority-1');
      expect(component.getPriorityClass(5)).toBe('priority-5');
      expect(component.getPriorityClass(null)).toBe('');
    });

    it('should emit priorityChange on change', () => {
      spyOn(component.priorityChange, 'emit');
      const row = mockData[0];
      const event: MatSelectChange = { value: 3, source: {} as MatSelect };

      component.onPriorityChange(event, row);

      expect(component.priorityChange.emit).toHaveBeenCalledWith({ row: row, newPriority: 3 });
    });
  });
});
