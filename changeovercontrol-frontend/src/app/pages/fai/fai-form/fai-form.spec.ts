import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiForm} from './fai-form';

describe('FaiForm', () => {
  let component: FaiForm;
  let fixture: ComponentFixture<FaiForm>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiForm]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiForm);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
