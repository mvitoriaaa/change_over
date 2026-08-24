import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiList} from './fai-list';

describe('FaiList', () => {
  let component: FaiList;
  let fixture: ComponentFixture<FaiList>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiList]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiList);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
