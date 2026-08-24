import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiSection} from './fai-section';

describe('FaiSection', () => {
  let component: FaiSection;
  let fixture: ComponentFixture<FaiSection>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiSection]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiSection);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
