import {ComponentFixture, TestBed} from '@angular/core/testing';

import {DashboardChangeoverHome} from './dashboard-changeover-home';

describe('DashboardChangeoverHome', () => {
  let component: DashboardChangeoverHome;
  let fixture: ComponentFixture<DashboardChangeoverHome>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardChangeoverHome]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DashboardChangeoverHome);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
