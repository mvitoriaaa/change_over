import {ComponentFixture, TestBed} from '@angular/core/testing';

import {DashboardChangeoverHistory} from './dashboard-changeover-history';

describe('DashboardChangeoverHistory', () => {
  let component: DashboardChangeoverHistory;
  let fixture: ComponentFixture<DashboardChangeoverHistory>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardChangeoverHistory]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DashboardChangeoverHistory);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
