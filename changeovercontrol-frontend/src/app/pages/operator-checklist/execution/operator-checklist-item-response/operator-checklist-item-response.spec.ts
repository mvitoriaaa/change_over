import {ComponentFixture, fakeAsync, TestBed, tick} from '@angular/core/testing';
import {OperatorChecklistItemResponse} from './operator-checklist-item-response';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {AuthService} from '../../../../services/auth.service';
import {NotificationService} from '../../../../services/notification-service';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {Subject} from 'rxjs';
import {
  ChecklistAction,
  IChecklistResult,
  IChecklistResultOperator,
  IChecklistResultReport
} from '../../../../models/checklist-execution';
import {HttpErrorResponse} from '@angular/common/http';

describe('OperatorChecklistItemResponse', () => {
  let component: OperatorChecklistItemResponse;
  let fixture: ComponentFixture<OperatorChecklistItemResponse>;
  let checklistServiceSpy: jasmine.SpyObj<ChecklistExecutionService>;
  let authServiceSpy: jasmine.SpyObj<AuthService>;
  let notificationServiceSpy: jasmine.SpyObj<NotificationService>;
  let needUpdateServiceSpy: jasmine.SpyObj<NeedUpdateService>;

  const mockDate = '2026-01-28T10:00:00.000Z';
  const mockOperatorId = '123';
  const mockOperatorName = 'TestUser';

  const mockInitialResult: IChecklistResult = {
    id: 1,
    startTime: null,
    endTime: null,
    value: 'SIM',
    checklistItem: {
      id: 1,
      post: { id: 1, name: 'Post 1', description: 'Post Description' },
      department: { id: 1, name: 'Dept 1', description: 'Department Description' },
      description: 'Test Item',
      activityTime: '10:00',
      createdBy: 'TestUser',
      result: {} as IChecklistResult,
      position: 1,
      requirements: []
    },
    resultReports: [],
    operators: []
  };

  beforeEach(async () => {
    const updateViewSubject = new Subject<string>();

    checklistServiceSpy = jasmine.createSpyObj('ChecklistExecutionService', [
      'updateChecklistItemResult',
      'createChecklistResultReport'
    ]);
    authServiceSpy = jasmine.createSpyObj('AuthService', ['getUserName', 'getUserId']);
    notificationServiceSpy = jasmine.createSpyObj('NotificationService', ['showError', 'showInfo']);
    needUpdateServiceSpy = jasmine.createSpyObj('NeedUpdateService', [], {
      updateView: updateViewSubject.asObservable(),
      subject: updateViewSubject
    });

    await TestBed.configureTestingModule({
      imports: [OperatorChecklistItemResponse],
      providers: [
        { provide: ChecklistExecutionService, useValue: checklistServiceSpy },
        { provide: AuthService, useValue: authServiceSpy },
        { provide: NotificationService, useValue: notificationServiceSpy },
        { provide: NeedUpdateService, useValue: needUpdateServiceSpy }
      ]
    }).compileComponents();

    jasmine.clock().install();
    jasmine.clock().mockDate(new Date(mockDate));

    fixture = TestBed.createComponent(OperatorChecklistItemResponse);
    component = fixture.componentInstance;

    authServiceSpy.getUserName.and.returnValue(mockOperatorName);
    authServiceSpy.getUserId.and.returnValue(mockOperatorId);

    component.result.set(mockInitialResult);
    component.status.set('pending');
  });

  afterEach(() => {
    jasmine.clock().uninstall();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('configMethod', () => {
    it('should set latest report when result reports exist', () => {
      const mockReports: IChecklistResultReport[] = [
        { id: 1, report: 'Old report', time: '2026-01-28T09:00:00.000Z' },
        { id: 2, report: 'Latest report', time: '2026-01-28T10:00:00.000Z' }
      ];

      component.result.update(val => ({
        ...val,
        resultReports: mockReports
      }));

      component.ngOnInit();

      expect(component.report()).toBe('Latest report');
    });
  });

  describe('onSelectOption', () => {
    it('should update status and create operator record when selecting NAO', fakeAsync(() => {
      const expectedOperator: IChecklistResultOperator = {
        id: 0,
        action: 'RESPONSE' as ChecklistAction,
        time: mockDate,
        value: 'NAO',
        operatorId: mockOperatorId,
        operatorName: mockOperatorName
      };

      component.result.update(val => ({ ...val, value: 'NAO' }));
      checklistServiceSpy.updateChecklistItemResult.and.resolveTo({
        ...mockInitialResult,
        value: 'NAO',
        operators: [expectedOperator]
      });

      component.onSelectOption();
      tick();

      expect(component.status()).toBe('pending');
      expect(checklistServiceSpy.updateChecklistItemResult).toHaveBeenCalledWith(
        mockInitialResult.id,
        {
          operatorName: mockOperatorName,
          operatorId: mockOperatorId,
          value: 'NAO'
        }
      );
    }));

    it('should handle error on update failure', fakeAsync(() => {
      const error = new HttpErrorResponse({ status: 500 });
      checklistServiceSpy.updateChecklistItemResult.and.rejectWith(error);
      const initialValue = component.result().value;
      const initialStatus = component.status();

      component.onSelectOption();
      tick();

      expect(component.result().value).toBe(initialValue);
      expect(component.status()).toBe(initialStatus);
      expect(notificationServiceSpy.showError).toHaveBeenCalledWith('Erro ao atualizar a resposta. Tente novamente.');
    }));
  });

  describe('onSaveReport', () => {
    it('should create new report successfully', fakeAsync(() => {
      const newReport = 'New test report';
      const expectedReport: IChecklistResultReport = {
        id: 1,
        report: newReport,
        time: mockDate
      };

      component.report.set(newReport);
      checklistServiceSpy.createChecklistResultReport.and.resolveTo(expectedReport);

      component.onSaveReport();
      tick();

      expect(checklistServiceSpy.createChecklistResultReport).toHaveBeenCalledWith(
        mockInitialResult.id,
        {
          report: newReport,
          operatorId: mockOperatorId
        }
      );
      expect(component.result().resultReports[0]).toEqual({
        id: 100000000,
        report: newReport,
        time: mockDate
      });
    }));

    it('should show info message for empty report', () => {
      component.report.set('   ');

      component.onSaveReport();

      expect(notificationServiceSpy.showInfo).toHaveBeenCalledWith('Por favor, preencha o campo de ocorrência.');
      expect(checklistServiceSpy.createChecklistResultReport).not.toHaveBeenCalled();
    });

    it('should handle error when creating report fails', fakeAsync(() => {
      const error = new HttpErrorResponse({ status: 500 });
      const initialReports = [...component.result().resultReports];

      component.report.set('Test report');
      checklistServiceSpy.createChecklistResultReport.and.rejectWith(error);

      component.onSaveReport();
      tick();

      expect(component.result().resultReports).toEqual(initialReports);
      expect(notificationServiceSpy.showError).toHaveBeenCalledWith('Erro ao atualizar a resposta. Tente novamente.');
    }));
  });
});
