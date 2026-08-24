import {ComponentFixture, TestBed} from '@angular/core/testing';

import {AppModalDelivery} from './app-modal-delivery';

describe('AppModalDelivery', () => {
  let component: AppModalDelivery;
  let fixture: ComponentFixture<AppModalDelivery>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppModalDelivery]
    })
    .compileComponents();

    fixture = TestBed.createComponent(AppModalDelivery);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
