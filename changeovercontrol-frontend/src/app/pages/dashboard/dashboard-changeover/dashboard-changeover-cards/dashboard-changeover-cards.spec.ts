import {ComponentFixture, TestBed} from '@angular/core/testing';

import {DashboardChangeoverCards} from './dashboard-changeover-cards';

describe('DashboardChangeoverCards', () => {
  let component: DashboardChangeoverCards;
  let fixture: ComponentFixture<DashboardChangeoverCards>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardChangeoverCards]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DashboardChangeoverCards);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
