import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiDynamicSections} from './fai-dynamic-sections';

describe('FaiDynamicSections', () => {
  let component: FaiDynamicSections;
  let fixture: ComponentFixture<FaiDynamicSections>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiDynamicSections]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiDynamicSections);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
