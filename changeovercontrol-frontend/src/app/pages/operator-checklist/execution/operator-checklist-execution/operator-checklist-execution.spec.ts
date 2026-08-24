import {ComponentFixture, fakeAsync, TestBed, tick} from '@angular/core/testing';
import {OperatorChecklistExecution} from './operator-checklist-execution';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {NotificationService} from '../../../../services/notification-service';
import {WebsocketService} from '../../../../shared/websocket/services/websocket.service';
import {AuthService} from '../../../../services/auth.service';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {ActivatedRoute, Router} from '@angular/router';
import {BehaviorSubject, of, Subject} from 'rxjs';
import {IChecklistExecution, IChecklistItem, IChecklistResult} from '../../../../models/checklist-execution';
import {HttpErrorResponse} from '@angular/common/http';
import {WebsocketTopics} from '../../../../shared/websocket/enums/websocket-topics';
import {
  websocketBodyChecklistCreateReportEvent,
  websocketBodyChecklistStartResultEvent,
  websocketBodyChecklistUpdateResultEvent
} from '../../../../shared/websocket/interfaces/websocket-messages';

function createMockChecklistItem(id: number, position: number): IChecklistItem {
  return {
    id: id,
    post: {id: 1, name: 'Post 1', description: 'Post Description'},
    department: {id: 1, name: 'Dept 1', description: 'Department Description'},
    description: `Test Item ${id}`,
    activityTime: '00:30:00',
    createdBy: 'TestUser',
    result: {} as IChecklistResult,
    position: position,
    requirements: []
  };
}

function createMockResult(id: number, itemId: number, position: number): IChecklistResult {
  return {
    id: id,
    startTime: '2026-01-28T09:00:00.000Z',
    endTime: null,
    value: '',
    checklistItem: createMockChecklistItem(itemId, position),
    resultReports: [],
    operators: []
  };
}

function createMockChecklistExecution(): IChecklistExecution {
  const items = [
    createMockChecklistItem(101, 1),
    createMockChecklistItem(102, 2),
    createMockChecklistItem(103, 3)
  ];

  const results = [
    createMockResult(1, 101, 1),
    createMockResult(2, 102, 2),
    createMockResult(3, 103, 3)
  ];

  return {
    id: 1,
    workOrder: {
      id: 1,
      woSapNumber: 'WO-12345',
      woNumber: '12345',
      partNumber: 'PN-001',
      smtLine: 'LINE-01',
      priority: 1,
      status: 'IN_PROGRESS',
      createdAt: '2026-01-28T10:00:00.000Z'
    } as any,
    checklist: {
      id: 1,
      productName: 'Test Product',
      partNumber: 'PN-001',
      status: 'APPROVED',
      enable: true,
      createdBy: 'TestUser',
      uploadedAt: '2026-01-28T08:00:00.000Z',
      type: 'Single',
      observation: 'Test observation',
      itensChecklist: items,
      totalTime: '02:00:00',
      lineSmt: {name: 'SMT-01', description: 'SMT Line 01'}
    },
    startTime: '2026-01-28T09:00:00.000Z',
    endTime: null,
    status: 'IN_PROGRESS',
    createdAt: '2026-01-28T08:00:00.000Z',
    results: results
  };
}

describe('OperatorChecklistExecution', () => {
  let component: OperatorChecklistExecution;
  let fixture: ComponentFixture<OperatorChecklistExecution>;
  let checklistServiceSpy: jasmine.SpyObj<ChecklistExecutionService>;
  let notificationServiceSpy: jasmine.SpyObj<NotificationService>;
  let websocketServiceSpy: jasmine.SpyObj<WebsocketService>;
  let authServiceSpy: jasmine.SpyObj<AuthService>;
  let needUpdateServiceSpy: jasmine.SpyObj<NeedUpdateService>;
  let routerSpy: jasmine.SpyObj<Router>;
  let updateViewSubject: BehaviorSubject<string>;
  let paramsSubject: BehaviorSubject<any>;
  let websocketTopicSubjects: Map<string, Subject<any>>;

  const mockChecklistId = 1;
  const mockOperatorId = '123';
  const mockOperatorName = 'TestUser';

  beforeEach(async () => {
    updateViewSubject = new BehaviorSubject<string>('');
    paramsSubject = new BehaviorSubject({id: mockChecklistId});
    websocketTopicSubjects = new Map();

    websocketTopicSubjects.set(WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED, new Subject());
    websocketTopicSubjects.set(WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED, new Subject());
    websocketTopicSubjects.set(WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED, new Subject());

    checklistServiceSpy = jasmine.createSpyObj('ChecklistExecutionService', [
      'getChecklistExecutionById',
      'startChecklistItem',
      'updateChecklistItemResult',
      'createChecklistResultReport'
    ]);

    notificationServiceSpy = jasmine.createSpyObj('NotificationService', [
      'showError',
      'showInfo',
      'showSuccess',
      'showWarning'
    ]);

    websocketServiceSpy = jasmine.createSpyObj('WebsocketService', [
      'subscribeToTopics',
      'unsubscribeFromTopics',
      'getTopicObservable'
    ]);

    websocketServiceSpy.getTopicObservable.and.callFake((topic: any) => {
      return websocketTopicSubjects.get(topic)?.asObservable() || of();
    });

    authServiceSpy = jasmine.createSpyObj('AuthService', ['isAuthenticated', 'getUserId', 'getUserName']);
    authServiceSpy.isAuthenticated.and.returnValue(true);
    authServiceSpy.getUserId.and.returnValue(mockOperatorId);
    authServiceSpy.getUserName.and.returnValue(mockOperatorName);

    needUpdateServiceSpy = jasmine.createSpyObj('NeedUpdateService', [], {
      updateView: updateViewSubject.asObservable(),
      subject: updateViewSubject
    });

    routerSpy = jasmine.createSpyObj('Router', ['navigate']);
    routerSpy.navigate.and.returnValue(Promise.resolve(true));

    await TestBed.configureTestingModule({
      imports: [OperatorChecklistExecution],
      providers: [
        {provide: ChecklistExecutionService, useValue: checklistServiceSpy},
        {provide: NotificationService, useValue: notificationServiceSpy},
        {provide: WebsocketService, useValue: websocketServiceSpy},
        {provide: AuthService, useValue: authServiceSpy},
        {provide: NeedUpdateService, useValue: needUpdateServiceSpy},
        {provide: Router, useValue: routerSpy},
        {
          provide: ActivatedRoute,
          useValue: {
            params: paramsSubject.asObservable()
          }
        }
      ]
    }).compileComponents();
  });

  function initializeComponent(): void {
    fixture = TestBed.createComponent(OperatorChecklistExecution);
    component = fixture.componentInstance;
  }

  describe('Component creation', () => {
    it('should create', () => {
      initializeComponent();
      expect(component).toBeTruthy();
    });
  });

  describe('ngOnInit', () => {
    it('should load checklist when authenticated', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      expect(checklistServiceSpy.getChecklistExecutionById).toHaveBeenCalledWith(mockChecklistId);
      expect(websocketServiceSpy.subscribeToTopics).toHaveBeenCalled();
    }));

    it('should not load checklist when not authenticated', fakeAsync(() => {
      authServiceSpy.isAuthenticated.and.returnValue(false);

      initializeComponent();
      component.ngOnInit();
      tick();

      expect(checklistServiceSpy.getChecklistExecutionById).not.toHaveBeenCalled();
    }));

    it('should navigate away when no results', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results = [];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      expect(routerSpy.navigate).toHaveBeenCalledWith(['/change-over-control', 'checklist', 'operador']);
    }));

    it('should handle error loading checklist', fakeAsync(() => {
      const error = new HttpErrorResponse({status: 500, error: {message: 'Server error'}});
      checklistServiceSpy.getChecklistExecutionById.and.rejectWith(error);

      initializeComponent();
      component.ngOnInit();
      tick();

      expect(routerSpy.navigate).toHaveBeenCalledWith(['/change-over-control', 'checklist', 'operador']);
      expect(notificationServiceSpy.showError).toHaveBeenCalled();
    }));

    it('should set isLoading correctly during load', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();

      expect((component as any).isLoading()).toBe(true);

      tick();

      expect((component as any).isLoading()).toBe(false);
    }));
  });

  describe('ngOnDestroy', () => {
    it('should unsubscribe from websocket topics', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      component.ngOnDestroy();

      expect(websocketServiceSpy.unsubscribeFromTopics).toHaveBeenCalled();
    }));
  });

  describe('loadChecklist', () => {
    it('should sort checklist items by position', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.checklist.itensChecklist = [
        createMockChecklistItem(103, 3),
        createMockChecklistItem(101, 1),
        createMockChecklistItem(102, 2)
      ];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const items = component.checklistExecution()?.checklist.itensChecklist;
      expect(items?.[0].position).toBe(1);
      expect(items?.[1].position).toBe(2);
      expect(items?.[2].position).toBe(3);
    }));

    it('should populate results map', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const results = (component as any).results();
      expect(results.size).toBe(3);
    }));

    it('should populate showResults array', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBe(3);
    }));

    it('should populate itemsOkDict', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results[0].endTime = '2026-01-28T10:00:00.000Z';
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const itemsOkDict = (component as any).itemsOkDict();
      expect(itemsOkDict.get(101)).toBe(true);
      expect(itemsOkDict.get(102)).toBe(false);
    }));
  });

  describe('onFilter', () => {
    beforeEach(fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();
    }));

    it('should do nothing when checklistExecution is undefined', () => {
      component.checklistExecution.set(undefined);

      component.onFilter();

      expect((component as any).showResults().length).toBe(3);
    });

    it('should filter results by description', () => {
      component.searchTerm.set('Test Item 1');

      component.onFilter();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBe(1);
    });

    it('should filter results by post name', () => {
      component.searchTerm.set('Post 1');

      component.onFilter();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBe(3);
    });

    it('should filter results by department name', () => {
      component.searchTerm.set('Dept 1');

      component.onFilter();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBe(3);
    });

    it('should be case insensitive', () => {
      component.searchTerm.set('test item');

      component.onFilter();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBeGreaterThan(0);
    });

    it('should reset filter when search term is empty', () => {
      component.searchTerm.set('Test Item 1');
      component.onFilter();

      component.searchTerm.set('');
      component.onFilter();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBe(3);
    });

    it('should handle no matching results', () => {
      component.searchTerm.set('NonExistent');

      component.onFilter();

      const showResults = (component as any).showResults();
      expect(showResults.length).toBe(0);
    });
  });

  describe('Websocket message handlers', () => {
    beforeEach(fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();
    }));

    describe('handleStartItem', () => {
      it('should update result when receiving start event', fakeAsync(() => {
        const startEvent: websocketBodyChecklistStartResultEvent = {
          checklistOperationId: mockChecklistId,
          result: {
            id: 1,
            startTime: '2026-01-28T10:00:00.000Z',
            endTime: null,
            value: '',
            checklistItem: createMockChecklistItem(101, 1),
            resultReports: [],
            operators: [{
              id: 1,
              action: 'PLAY',
              time: '2026-01-28T10:00:00.000Z',
              value: null,
              operatorId: 'otherOperator',
              operatorName: 'Other'
            }],
            operatorId: 'otherOperator'
          } as any
        };

        websocketTopicSubjects.get(WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED)?.next(startEvent);
        tick();

        const result = (component as any).results().get(1);
        expect(result?.startTime).toBe('2026-01-28T10:00:00.000Z');
      }));

      it('should ignore events from same operator', fakeAsync(() => {
        const startEvent: websocketBodyChecklistStartResultEvent = {
          checklistOperationId: mockChecklistId,
          result: {
            id: 1,
            startTime: '2026-01-28T11:00:00.000Z',
            endTime: null,
            value: '',
            checklistItem: createMockChecklistItem(101, 1),
            resultReports: [],
            operators: [],
            operatorId: mockOperatorId
          } as any
        };

        const initialStartTime = (component as any).results().get(1)?.startTime;

        websocketTopicSubjects.get(WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED)?.next(startEvent);
        tick();

        const result = (component as any).results().get(1);
        expect(result?.startTime).toBe(initialStartTime);
      }));

      it('should ignore events from different checklist', fakeAsync(() => {
        const startEvent: websocketBodyChecklistStartResultEvent = {
          checklistOperationId: 999,
          result: {
            id: 1,
            startTime: '2026-01-28T11:00:00.000Z',
            endTime: null,
            value: '',
            checklistItem: createMockChecklistItem(101, 1),
            resultReports: [],
            operators: [],
            operatorId: 'otherOperator'
          } as any
        };

        const initialStartTime = (component as any).results().get(1)?.startTime;

        websocketTopicSubjects.get(WebsocketTopics.CHECKLIST_OPERATION_RESULT_STARTED)?.next(startEvent);
        tick();

        const result = (component as any).results().get(1);
        expect(result?.startTime).toBe(initialStartTime);
      }));
    });

    describe('handleUpdateResult', () => {
      it('should update result when receiving update event', fakeAsync(() => {
        const updateEvent: websocketBodyChecklistUpdateResultEvent = {
          checklistOperationId: mockChecklistId,
          checklistOperationResult: {
            id: 1,
            startTime: '2026-01-28T09:00:00.000Z',
            endTime: '2026-01-28T10:00:00.000Z',
            value: 'SIM',
            checklistItem: createMockChecklistItem(101, 1),
            resultReports: [],
            operators: [{
              id: 1,
              action: 'RESPONSE',
              time: '2026-01-28T10:00:00.000Z',
              value: 'SIM',
              operatorId: 'otherOperator',
              operatorName: 'Other'
            }],
            operatorId: 'otherOperator'
          } as any
        };

        websocketTopicSubjects.get(WebsocketTopics.CHECKLIST_OPERATION_RESULT_UPDATED)?.next(updateEvent);
        tick();

        const result = (component as any).results().get(1);
        expect(result?.value).toBe('SIM');
        expect(result?.endTime).toBe('2026-01-28T10:00:00.000Z');
      }));
    });

    describe('handleCreateReport', () => {
      it('should add report when receiving create report event', fakeAsync(() => {
        const reportEvent: websocketBodyChecklistCreateReportEvent = {
          checklistOperationId: mockChecklistId,
          checklistOperationResultReport: {
            id: 1,
            report: 'Test report',
            time: '2026-01-28T10:00:00.000Z',
            checklistOperationResult: {id: 1} as IChecklistResult,
            operatorId: 'otherOperator'
          } as any
        };

        websocketTopicSubjects.get(WebsocketTopics.CHECKLIST_OPERATION_RESULT_REPORT_CREATED)?.next(reportEvent);
        tick();

        const result = (component as any).results().get(1);
        expect(result?.resultReports.length).toBe(1);
        expect(result?.resultReports[0].report).toBe('Test report');
      }));
    });
  });

  describe('Progress calculation', () => {
    it('should calculate progress correctly', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results[0].value = 'SIM';
      mockExecution.results[0].endTime = '2026-01-28T10:00:00.000Z';
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const progress = component.totalProgress();
      expect(progress?.progress).toBe(33);
      expect(progress?.itemsToGo).toBe(2);
    }));

    it('should calculate 100% progress when all items completed', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results.forEach(r => {
        r.value = 'SIM';
        r.endTime = '2026-01-28T10:00:00.000Z';
      });
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const progress = component.totalProgress();
      expect(progress?.progress).toBe(100);
      expect(progress?.itemsToGo).toBe(0);
    }));

    it('should count NA as completed', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results[0].value = 'NA';
      mockExecution.results[0].endTime = '2026-01-28T10:00:00.000Z';
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const progress = component.totalProgress();
      expect(progress?.progress).toBe(33);
    }));

    it('should calculate reports correctly', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results[0].resultReports = [
        {id: 1, report: 'Report 1', time: '2026-01-28T10:00:00.000Z'}
      ];
      mockExecution.results[0].endTime = '2026-01-28T10:00:00.000Z';
      mockExecution.results[1].resultReports = [
        {id: 2, report: 'Report 2', time: '2026-01-28T10:00:00.000Z'}
      ];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const progress = component.totalProgress();
      expect(progress?.totalReports).toBe(2);
      expect(progress?.totalReportsSolved).toBe(1);
      expect(progress?.totalReportsUnsolved).toBe(1);
    }));
  });

  describe('Operators management', () => {
    it('should set operators from results', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results[0].operators = [{
        id: 1,
        action: 'PLAY',
        time: '2026-01-28T09:00:00.000Z',
        value: null,
        operatorId: 'op1',
        operatorName: 'Operator 1'
      }];
      mockExecution.results[1].operators = [{
        id: 2,
        action: 'PLAY',
        time: '2026-01-28T09:30:00.000Z',
        value: null,
        operatorId: 'op2',
        operatorName: 'Operator 2'
      }];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const operators = component.operators();
      expect(operators.length).toBe(2);
    }));

    it('should update operator time when appearing in multiple results', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.results[0].operators = [{
        id: 1,
        action: 'PLAY',
        time: '2026-01-28T09:00:00.000Z',
        value: null,
        operatorId: 'op1',
        operatorName: 'Operator 1'
      }];
      mockExecution.results[1].operators = [{
        id: 2,
        action: 'PLAY',
        time: '2026-01-28T09:30:00.000Z',
        value: null,
        operatorId: 'op1',
        operatorName: 'Operator 1'
      }];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const operators = component.operators();
      expect(operators.length).toBe(1);
      expect(operators[0].time).toBe('2026-01-28T09:30:00.000Z');
    }));

    it('should not set operators when results is empty', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      (component as any).results.set(new Map());
      (component as any).setOperators();

      expect(component.operators().length).toBe(0);
    }));
  });

  describe('NeedUpdateService subscription', () => {
    it('should update view when receiving update event', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      spyOn(component as any, 'setOperators');

      updateViewSubject.next('SomeComponent');
      tick();

      expect((component as any).setOperators).toHaveBeenCalled();
    }));

    it('should not update when receiving empty string', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      spyOn(component as any, 'setOperators');

      updateViewSubject.next('');
      tick();

      expect((component as any).setOperators).not.toHaveBeenCalled();
    }));
  });

  describe('Route params subscription', () => {
    it('should update checklistId when params change', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();

      paramsSubject.next({id: 5});
      tick();

      expect((component as any)._checklistId()).toBe(5);
    }));
  });

  describe('Edge cases', () => {
    it('should handle undefined checklistExecution gracefully', () => {
      initializeComponent();

      expect(() => component.onFilter()).not.toThrow();
    });

    it('should handle empty checklist items', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.checklist.itensChecklist = [];
      mockExecution.results = [];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      expect(routerSpy.navigate).toHaveBeenCalled();
    }));

    it('should handle requirements sorting', fakeAsync(() => {
      const mockExecution = createMockChecklistExecution();
      mockExecution.checklist.itensChecklist[0].requirements = [
        {id: 3, post: 'P', department: 'D', description: 'Req 3', position: 3},
        {id: 1, post: 'P', department: 'D', description: 'Req 1', position: 1},
        {id: 2, post: 'P', department: 'D', description: 'Req 2', position: 2}
      ];
      checklistServiceSpy.getChecklistExecutionById.and.resolveTo(mockExecution);

      initializeComponent();
      component.ngOnInit();
      tick();

      const requirements = component.checklistExecution()?.checklist.itensChecklist[0].requirements;
      expect(requirements?.[0].position).toBe(1);
      expect(requirements?.[1].position).toBe(2);
      expect(requirements?.[2].position).toBe(3);
    }));
  });
});
