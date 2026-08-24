import {ComponentFixture, TestBed} from '@angular/core/testing';

import {AppViewDetails} from './app-view-details';

describe('AppViewDetails', () => {
  let component: AppViewDetails;
  let fixture: ComponentFixture<AppViewDetails>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppViewDetails]
    })
    .compileComponents();

    fixture = TestBed.createComponent(AppViewDetails);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
