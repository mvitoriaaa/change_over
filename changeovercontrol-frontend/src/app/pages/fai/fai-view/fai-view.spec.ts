import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiView} from './fai-view';

describe('FaiView', () => {
  let component: FaiView;
  let fixture: ComponentFixture<FaiView>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiView]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiView);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
