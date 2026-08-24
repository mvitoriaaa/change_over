import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiHome} from './fai-home';

describe('FaiHome', () => {
  let component: FaiHome;
  let fixture: ComponentFixture<FaiHome>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiHome]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiHome);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
