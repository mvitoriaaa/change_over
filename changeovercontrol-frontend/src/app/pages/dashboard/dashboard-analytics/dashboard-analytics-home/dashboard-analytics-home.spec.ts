import {ComponentFixture, TestBed} from '@angular/core/testing';

import {DashboardAnalyticsHome} from './dashboard-analytics-home';

describe('DashboardAnalyticsHome', () => {
  let component: DashboardAnalyticsHome;
  let fixture: ComponentFixture<DashboardAnalyticsHome>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardAnalyticsHome]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DashboardAnalyticsHome);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
