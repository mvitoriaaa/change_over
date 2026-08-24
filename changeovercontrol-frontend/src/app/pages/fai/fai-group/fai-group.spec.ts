import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiGroup} from './fai-group';

describe('FaiGroup', () => {
  let component: FaiGroup;
  let fixture: ComponentFixture<FaiGroup>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiGroup]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiGroup);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
