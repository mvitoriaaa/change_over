import {Component, signal} from '@angular/core';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {By} from '@angular/platform-browser';
import {BehaviorSubject} from 'rxjs';

import {OperatorChecklistItems} from './operator-checklist-items';
import {IChecklistResult} from '../../../../models/checklist-execution';
import {NeedUpdateService} from '../../../../services/need-update-service';
import {ChecklistExecutionService} from '../../../../services/checklist/checklist-execution-service';
import {AuthService} from '../../../../services/auth.service';
import {NotificationService} from '../../../../services/notification-service';

function createMockResult(id: number, itemId: number): IChecklistResult {
  return {
    id,
    startTime: '2026-01-28T10:00:00.000Z',
    endTime: null,
    value: '',
    checklistItem: {
      id: itemId,
      post: { id: 1, name: 'Post', description: 'Post desc' },
      department: { id: 1, name: 'Dept', description: 'Dept desc' },
      description: `Item ${id}`,
      activityTime: '00:30:00',
      createdBy: 'Tester',
      result: {} as IChecklistResult,
      position: id,
      requirements: []
    },
    resultReports: [],
    operators: []
  };
}

@Component({
  selector: 'app-test-host',
  standalone: true,
  imports: [OperatorChecklistItems],
  template: `
    <app-operator-checklist-items
      [(itemsOkDict)]="itemsOkDict"
      [(results)]="results"
      [showItems]="showItems()"
    />
  `
})
class TestHostComponent {
  itemsOkDict = signal(new Map<number, boolean>());
  results = signal(new Map<number, IChecklistResult>());
  showItems = signal<number[]>([]);
}

describe('OperatorChecklistItems', () => {
  let fixture: ComponentFixture<TestHostComponent>;
  let host: TestHostComponent;
  let component: OperatorChecklistItems;

  beforeEach(async () => {
    const updateView$ = new BehaviorSubject('');

    await TestBed.configureTestingModule({
      imports: [TestHostComponent],
      providers: [
        {
          provide: NeedUpdateService,
          useValue: {
            updateView: updateView$.asObservable(),
            subject: updateView$
          }
        },
        {
          provide: ChecklistExecutionService,
          useValue: jasmine.createSpyObj('ChecklistExecutionService', [
            'startChecklistItem',
            'updateChecklistItemResult',
            'createChecklistResultReport'
          ])
        },
        {
          provide: AuthService,
          useValue: jasmine.createSpyObj('AuthService', ['getUserName', 'getUserId'])
        },
        {
          provide: NotificationService,
          useValue: jasmine.createSpyObj('NotificationService', [
            'showError',
            'showInfo',
            'showSuccess'
          ])
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(TestHostComponent);
    host = fixture.componentInstance;

    host.results.set(
      new Map([
        [1, createMockResult(1, 101)],
        [2, createMockResult(2, 102)],
        [3, createMockResult(3, 103)]
      ])
    );

    host.itemsOkDict.set(
      new Map([
        [101, false],
        [102, false],
        [103, false]
      ])
    );

    host.showItems.set([1, 2, 3]);

    fixture.detectChanges();

    component = fixture.debugElement.query(
      By.directive(OperatorChecklistItems)
    ).componentInstance;
  });

  it('creates the component', () => {
    expect(component).toBeTruthy();
  });

  describe('inputs and models', () => {
    it('receives ModelSignal values from host', () => {
      expect(component.results().size).toBe(3);
      expect(component.itemsOkDict().size).toBe(3);
      expect(component.showItems()).toEqual([1, 2, 3]);
    });

    it('reacts to showItems updates from host', () => {
      host.showItems.set([2]);
      fixture.detectChanges();

      expect(component.showItems()).toEqual([2]);
    });
  });

  describe('updateResult()', () => {
    it('updates an existing result by id', () => {
      const updated = createMockResult(1, 101);
      updated.value = 'SIM';

      component.updateResult(updated);

      expect(component.results().get(1)?.value).toBe('SIM');
    });

    it('adds a new result if id does not exist', () => {
      component.updateResult(createMockResult(4, 104));

      expect(component.results().size).toBe(4);
      expect(component.results().has(4)).toBeTrue();
    });

    it('does not remove existing entries when updating one', () => {
      component.updateResult(
        Object.assign(createMockResult(2, 102), { value: 'NAO' })
      );

      expect(component.results().get(1)).toBeTruthy();
      expect(component.results().get(2)?.value).toBe('NAO');
      expect(component.results().get(3)).toBeTruthy();
    });

    it('keeps the same Map reference (mutative update)', () => {
      const initialRef = component.results();

      component.updateResult(createMockResult(1, 101));

      expect(component.results()).toBe(initialRef);
    });
  });

  describe('two-way model binding', () => {
    it('syncs results changes back to host', () => {
      component.updateResult(
        Object.assign(createMockResult(1, 101), { value: 'SIM' })
      );

      fixture.detectChanges();

      expect(host.results().get(1)?.value).toBe('SIM');
    });

    it('syncs itemsOkDict changes back to host', () => {
      const map = new Map<number, boolean>([[101, true]]);
      component.itemsOkDict.set(map);
      fixture.detectChanges();

      expect(host.itemsOkDict().get(101)).toBe(true);
    });
  });

  describe('edge cases', () => {
    it('handles empty results map', () => {
      host.results.set(new Map());
      fixture.detectChanges();

      expect(component.results().size).toBe(0);
    });

    it('handles repeated updates on same id', () => {
      component.updateResult(
        Object.assign(createMockResult(1, 101), { value: 'A' })
      );
      component.updateResult(
        Object.assign(createMockResult(1, 101), { value: 'B' })
      );

      expect(component.results().get(1)?.value).toBe('B');
    });

    it('supports large maps without breaking', () => {
      const large = new Map<number, IChecklistResult>();
      for (let i = 1; i <= 200; i++) {
        large.set(i, createMockResult(i, i * 10));
      }

      host.results.set(large);
      fixture.detectChanges();

      expect(component.results().size).toBe(200);
    });
  });

  describe('component metadata', () => {
    it('is standalone', () => {
      expect((OperatorChecklistItems as any).ɵcmp.standalone).toBeTrue();
    });

    it('uses the correct selector', () => {
      expect((OperatorChecklistItems as any).ɵcmp.selectors[0][0])
        .toBe('app-operator-checklist-items');
    });
  });
});
