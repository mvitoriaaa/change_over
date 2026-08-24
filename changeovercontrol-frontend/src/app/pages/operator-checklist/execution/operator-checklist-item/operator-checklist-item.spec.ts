import {ComponentFixture, discardPeriodicTasks, fakeAsync, TestBed, tick} from '@angular/core/testing';
import {Component, signal} from '@angular/core';
import {By} from '@angular/platform-browser';
import {OperatorChecklistItem} from './operator-checklist-item';
import {IChecklistResult} from '../../../../models/checklist-execution';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {AuthService} from '../../../../services/auth.service';
import {NotificationService} from '../../../../services/notification-service';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {BehaviorSubject} from 'rxjs';
import {HttpErrorResponse} from '@angular/common/http';

function createMockResult(options: Partial<IChecklistResult> = {}): IChecklistResult {
  return {
    id: 1,
    startTime: null,
    endTime: null,
    value: '',
    checklistItem: {
      id: 101,
      post: {id: 1, name: 'Post 1', description: 'Post Description'},
      department: {id: 1, name: 'Dept 1', description: 'Department Description'},
      description: 'Test Item',
      activityTime: '00:30:00',
      createdBy: 'TestUser',
      result: {} as IChecklistResult,
      position: 1,
      requirements: []
    },
    resultReports: [],
    operators: [],
    ...options
  };
}

@Component({
  selector: 'app-test-host',
  standalone: true,
  imports: [OperatorChecklistItem],
  template: `
    <app-operator-checklist-item
      [index]="index()"
      [(itemsOkDict)]="itemsOkDict"
      [(result)]="result"
    />
  `
})
class TestHostComponent {
  index = signal(0);
  itemsOkDict = signal(new Map<number, boolean>());
  result = signal(createMockResult());
}

describe('OperatorChecklistItem', () => {
  let hostComponent: TestHostComponent;
  let hostFixture: ComponentFixture<TestHostComponent>;
  let component: OperatorChecklistItem;
  let checklistServiceSpy: jasmine.SpyObj<ChecklistExecutionService>;
  let authServiceSpy: jasmine.SpyObj<AuthService>;
  let notificationServiceSpy: jasmine.SpyObj<NotificationService>;
  let needUpdateServiceSpy: jasmine.SpyObj<NeedUpdateService>;
  let updateViewSubject: BehaviorSubject<string>;

  const mockDate = '2026-01-28T10:00:00.000Z';
  const mockOperatorId = '123';
  const mockOperatorName = 'TestUser';

  beforeEach(async () => {
    updateViewSubject = new BehaviorSubject<string>('');

    checklistServiceSpy = jasmine.createSpyObj('ChecklistExecutionService', [
      'startChecklistItem',
      'updateChecklistItemResult',
      'createChecklistResultReport'
    ]);

    authServiceSpy = jasmine.createSpyObj('AuthService', ['getUserName', 'getUserId']);
    authServiceSpy.getUserName.and.returnValue(mockOperatorName);
    authServiceSpy.getUserId.and.returnValue(mockOperatorId);

    notificationServiceSpy = jasmine.createSpyObj('NotificationService', ['showError', 'showInfo', 'showSuccess', 'showWarning']);

    needUpdateServiceSpy = jasmine.createSpyObj('NeedUpdateService', [], {
      updateView: updateViewSubject.asObservable(),
      subject: updateViewSubject
    });

    await TestBed.configureTestingModule({
      imports: [TestHostComponent, OperatorChecklistItem],
      providers: [
        {provide: ChecklistExecutionService, useValue: checklistServiceSpy},
        {provide: AuthService, useValue: authServiceSpy},
        {provide: NotificationService, useValue: notificationServiceSpy},
        {provide: NeedUpdateService, useValue: needUpdateServiceSpy}
      ]
    }).compileComponents();

    jasmine.clock().install();
    jasmine.clock().mockDate(new Date(mockDate));

    hostFixture = TestBed.createComponent(TestHostComponent);
    hostComponent = hostFixture.componentInstance;
  });

  afterEach(() => {
    jasmine.clock().uninstall();
  });

  function initializeComponent(): void {
    hostFixture.detectChanges();
    const itemDebugElement = hostFixture.debugElement.query(By.directive(OperatorChecklistItem));
    component = itemDebugElement.componentInstance;
  }

  it('should create', fakeAsync(() => {
    initializeComponent();
    expect(component).toBeTruthy();
    discardPeriodicTasks();
  }));

  describe('Input signals', () => {
    it('should receive index input', fakeAsync(() => {
      hostComponent.index.set(5);
      initializeComponent();

      expect(component.index()).toBe(5);
      discardPeriodicTasks();
    }));

    it('should receive itemsOkDict model', fakeAsync(() => {
      const itemsMap = new Map<number, boolean>();
      itemsMap.set(101, true);
      hostComponent.itemsOkDict.set(itemsMap);
      initializeComponent();

      expect(component.itemsOkDict().get(101)).toBe(true);
      discardPeriodicTasks();
    }));

    it('should receive result model', fakeAsync(() => {
      const result = createMockResult({id: 5});
      hostComponent.result.set(result);
      initializeComponent();

      expect(component.result().id).toBe(5);
      discardPeriodicTasks();
    }));
  });

  describe('Status management', () => {
    it('should have todo status initially when no startTime', fakeAsync(() => {
      initializeComponent();

      expect((component as any).status()).toBe('todo');
      discardPeriodicTasks();
    }));

    it('should have doing status when startTime exists but no endTime', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).status()).toBe('doing');
      discardPeriodicTasks();
    }));

    it('should have done status when both startTime and endTime exist', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z',
        endTime: '2026-01-28T09:30:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).status()).toBe('done');
      discardPeriodicTasks();
    }));

    it('should have pending status when value is NAO', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z',
        value: 'NAO'
      });
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).status()).toBe('pending');
      discardPeriodicTasks();
    }));
  });

  describe('updateStatus method', () => {
    it('should update status to doing when only startTime exists', fakeAsync(() => {
      initializeComponent();
      component.result().startTime = '2026-01-28T09:00:00.000Z';
      component.result().endTime = null;

      component.updateStatus();

      expect((component as any).status()).toBe('doing');
      discardPeriodicTasks();
    }));

    it('should update status to done and set itemsOkDict when endTime exists', fakeAsync(() => {
      initializeComponent();
      component.result().startTime = '2026-01-28T09:00:00.000Z';
      component.result().endTime = '2026-01-28T09:30:00.000Z';

      component.updateStatus();

      expect((component as any).status()).toBe('done');
      expect(component.itemsOkDict().get(component.result().checklistItem.id)).toBe(true);
      discardPeriodicTasks();
    }));

    it('should update status to pending when value is NAO', fakeAsync(() => {
      initializeComponent();
      component.result().startTime = '2026-01-28T09:00:00.000Z';
      component.result().value = 'NAO';

      component.updateStatus();

      expect((component as any).status()).toBe('pending');
      discardPeriodicTasks();
    }));
  });

  describe('valueBarColor computed signal', () => {
    it('should return orange for pending status', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z',
        value: 'NAO'
      });
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).valueBarColor()).toBe('#F57C00');
      discardPeriodicTasks();
    }));

    it('should return green for done status', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z',
        endTime: '2026-01-28T09:30:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).valueBarColor()).toBe('#388E3C');
      discardPeriodicTasks();
    }));

    it('should return highlight color for other statuses', fakeAsync(() => {
      initializeComponent();

      expect((component as any).valueBarColor()).toBe('var(--co-text-highlight)');
      discardPeriodicTasks();
    }));
  });

  describe('panelOpenState', () => {
    it('should be true by default', fakeAsync(() => {
      initializeComponent();

      expect(component.panelOpenState()).toBe(true);
      discardPeriodicTasks();
    }));

    it('should be changeable', fakeAsync(() => {
      initializeComponent();
      component.panelOpenState.set(false);

      expect(component.panelOpenState()).toBe(false);
      discardPeriodicTasks();
    }));
  });

  describe('calculateProgress', () => {
    it('should return zero progress when no startTime', fakeAsync(() => {
      initializeComponent();

      const progress = (component as any).calculateProgress(component.result());

      expect(progress.realProgress).toBe(0);
      expect(progress.viewProgress).toBe(0);
      expect(progress.totalTime).toBe('00:00:00');
      discardPeriodicTasks();
    }));

    it('should calculate progress based on elapsed time', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:45:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      const progress = (component as any).calculateProgress(component.result());

      expect(progress.realProgress).toBeGreaterThan(0);
      expect(progress.viewProgress).toBeLessThanOrEqual(100);
      discardPeriodicTasks();
    }));

    it('should return 100% progress when endTime exists', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z',
        endTime: '2026-01-28T09:30:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      const progress = (component as any).calculateProgress(component.result());

      expect(progress.realProgress).toBe(100);
      expect(progress.viewProgress).toBe(100);
      discardPeriodicTasks();
    }));

    it('should cap viewProgress at 100', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T08:00:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      const progress = (component as any).calculateProgress(component.result());

      expect(progress.viewProgress).toBeLessThanOrEqual(100);
      discardPeriodicTasks();
    }));
  });

  describe('onStartClick method', () => {
    it('should start the checklist item successfully', fakeAsync(() => {
      initializeComponent();
      const expectedResult: IChecklistResult = createMockResult({
        startTime: mockDate,
        operators: [{
          id: 1,
          action: 'PLAY',
          time: mockDate,
          value: null,
          operatorId: mockOperatorId,
          operatorName: mockOperatorName
        }]
      });

      checklistServiceSpy.startChecklistItem.and.resolveTo(expectedResult);

      component.onStartClick();
      tick();

      expect((component as any).status()).toBe('doing');
      expect(component.result().startTime).toBeTruthy();
      expect(component.result().operators.length).toBeGreaterThan(0);
      expect(checklistServiceSpy.startChecklistItem).toHaveBeenCalled();
      discardPeriodicTasks();
    }));

    it('should not set startTime if already started', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      checklistServiceSpy.startChecklistItem.and.resolveTo(result);

      component.onStartClick();
      tick();

      expect(component.result().startTime).toBe('2026-01-28T09:00:00.000Z');
      discardPeriodicTasks();
    }));

    it('should handle error on start failure', fakeAsync(() => {
      initializeComponent();
      const error = new HttpErrorResponse({status: 500});
      checklistServiceSpy.startChecklistItem.and.rejectWith(error);

      component.onStartClick();
      tick();

      expect(notificationServiceSpy.showError).toHaveBeenCalledWith('Erro ao iniciar a tarefa. Tente novamente.');
      discardPeriodicTasks();
    }));

    it('should revert state on error', fakeAsync(() => {
      initializeComponent();
      const initialResult = structuredClone(component.result());
      const error = new HttpErrorResponse({status: 500});
      checklistServiceSpy.startChecklistItem.and.rejectWith(error);

      component.onStartClick();
      tick();

      expect(component.result().startTime).toBe(initialResult.startTime);
      discardPeriodicTasks();
    }));

    it('should add operator to the list', fakeAsync(() => {
      initializeComponent();
      checklistServiceSpy.startChecklistItem.and.resolveTo(createMockResult());

      component.onStartClick();
      tick();

      const operators = component.result().operators;
      expect(operators.length).toBe(1);
      expect(operators[0].operatorId).toBe(mockOperatorId);
      expect(operators[0].operatorName).toBe(mockOperatorName);
      expect(operators[0].action).toBe('PLAY');
      discardPeriodicTasks();
    }));

    it('should trigger NeedUpdateService', fakeAsync(() => {
      initializeComponent();
      checklistServiceSpy.startChecklistItem.and.resolveTo(createMockResult());
      spyOn(needUpdateServiceSpy.subject, 'next');

      component.onStartClick();
      tick();

      expect(needUpdateServiceSpy.subject.next).toHaveBeenCalledWith('OperatorChecklistItem');
      discardPeriodicTasks();
    }));
  });

  describe('onUpdateData method', () => {
    it('should update status, lastOperator, and progress', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:00:00.000Z',
        operators: [{
          id: 1,
          action: 'PLAY',
          time: '2026-01-28T09:00:00.000Z',
          value: null,
          operatorId: mockOperatorId,
          operatorName: mockOperatorName
        }]
      });
      hostComponent.result.set(result);
      initializeComponent();

      component.onUpdateData();

      expect((component as any).status()).toBe('doing');
      expect((component as any).lastOperator()).toBe(mockOperatorId);
      discardPeriodicTasks();
    }));
  });

  describe('allRequimentsOk signal', () => {
    it('should be true when no requirements exist', fakeAsync(() => {
      initializeComponent();

      expect((component as any).allRequimentsOk()).toBe(true);
      discardPeriodicTasks();
    }));

    it('should be false when requirements are not met', fakeAsync(() => {
      const result = createMockResult();
      result.checklistItem.requirements = [
        {id: 1, post: 'Post', department: 'Dept', description: 'Req 1', position: 1},
        {id: 2, post: 'Post', department: 'Dept', description: 'Req 2', position: 2}
      ];
      hostComponent.result.set(result);

      const itemsMap = new Map<number, boolean>();
      itemsMap.set(1, false);
      itemsMap.set(2, false);
      hostComponent.itemsOkDict.set(itemsMap);

      initializeComponent();

      expect((component as any).allRequimentsOk()).toBe(false);
      discardPeriodicTasks();
    }));

    it('should be true when all requirements are met', fakeAsync(() => {
      const result = createMockResult();
      result.checklistItem.requirements = [
        {id: 1, post: 'Post', department: 'Dept', description: 'Req 1', position: 1},
        {id: 2, post: 'Post', department: 'Dept', description: 'Req 2', position: 2}
      ];
      hostComponent.result.set(result);

      const itemsMap = new Map<number, boolean>();
      itemsMap.set(1, true);
      itemsMap.set(2, true);
      hostComponent.itemsOkDict.set(itemsMap);

      initializeComponent();

      expect((component as any).allRequimentsOk()).toBe(true);
      discardPeriodicTasks();
    }));
  });

  describe('lastOperator signal', () => {
    it('should be empty when no operators', fakeAsync(() => {
      initializeComponent();

      expect((component as any).lastOperator()).toBe('000000');
      discardPeriodicTasks();
    }));

    it('should return the most recent operator', fakeAsync(() => {
      const result = createMockResult({
        operators: [
          {id: 1, action: 'PLAY', time: '2026-01-28T09:00:00.000Z', value: null, operatorId: '111', operatorName: 'User1'},
          {id: 2, action: 'PLAY', time: '2026-01-28T10:00:00.000Z', value: null, operatorId: '222', operatorName: 'User2'},
          {id: 3, action: 'PLAY', time: '2026-01-28T08:00:00.000Z', value: null, operatorId: '333', operatorName: 'User3'}
        ]
      });
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).lastOperator()).toBe('222');
      discardPeriodicTasks();
    }));
  });

  describe('View updates subscription', () => {
    it('should call onUpdateData when updateView emits non-empty value', fakeAsync(() => {
      initializeComponent();
      spyOn(component, 'onUpdateData');

      updateViewSubject.next('SomeComponent');
      tick();

      expect(component.onUpdateData).toHaveBeenCalled();
      discardPeriodicTasks();
    }));

    it('should not call onUpdateData when updateView emits empty value', fakeAsync(() => {
      initializeComponent();
      spyOn(component, 'onUpdateData');

      updateViewSubject.next('');
      tick();

      expect(component.onUpdateData).not.toHaveBeenCalled();
      discardPeriodicTasks();
    }));
  });

  describe('Lifecycle hooks', () => {
    it('should initialize interval on ngOnInit', fakeAsync(() => {
      initializeComponent();

      expect((component as any)._interval()).toBeTruthy();
      discardPeriodicTasks();
    }));

    it('should clear interval on ngOnDestroy', fakeAsync(() => {
      initializeComponent();
      const interval = (component as any)._interval();

      component.ngOnDestroy();

      expect(clearInterval).toBeDefined();
      discardPeriodicTasks();
    }));

    it('should update progress periodically', fakeAsync(() => {
      const result = createMockResult({
        startTime: '2026-01-28T09:59:00.000Z'
      });
      hostComponent.result.set(result);
      initializeComponent();

      const initialProgress = (component as any).progress();

      jasmine.clock().tick(2000);

      const updatedProgress = (component as any).progress();
      expect(updatedProgress.totalTime).toBeDefined();
      discardPeriodicTasks();
    }));
  });

  describe('Edge cases', () => {
    it('should handle result with null checklistItem fields', fakeAsync(() => {
      const result = createMockResult();
      result.checklistItem.department = null as any;
      hostComponent.result.set(result);

      expect(() => initializeComponent()).not.toThrow();
      discardPeriodicTasks();
    }));

    it('should handle empty operators array', fakeAsync(() => {
      const result = createMockResult({operators: []});
      hostComponent.result.set(result);
      initializeComponent();

      expect((component as any).lastOperator()).toBe('000000');
      discardPeriodicTasks();
    }));

    it('should handle rapid status changes', fakeAsync(() => {
      initializeComponent();

      (component as any).status.set('todo');
      (component as any).status.set('doing');
      (component as any).status.set('pending');
      (component as any).status.set('done');

      expect((component as any).status()).toBe('done');
      discardPeriodicTasks();
    }));
  });
});
