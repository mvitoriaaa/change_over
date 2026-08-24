import {ComponentFixture, TestBed} from '@angular/core/testing';

import {DashboardChangeoverCharts} from './dashboard-changeover-charts';

describe('DashboardChangeoverCharts', () => {
  let component: DashboardChangeoverCharts;
  let fixture: ComponentFixture<DashboardChangeoverCharts>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardChangeoverCharts]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DashboardChangeoverCharts);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
