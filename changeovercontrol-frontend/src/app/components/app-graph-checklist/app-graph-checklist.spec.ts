import {ComponentFixture, TestBed} from '@angular/core/testing';

import {AppGraphChecklist} from './app-graph-checklist';

describe('AppGraphChecklist', () => {
  let component: AppGraphChecklist;
  let fixture: ComponentFixture<AppGraphChecklist>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppGraphChecklist]
    })
    .compileComponents();

    fixture = TestBed.createComponent(AppGraphChecklist);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
