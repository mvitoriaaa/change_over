import {ComponentFixture, TestBed} from '@angular/core/testing';

import {FaiItem} from './fai-item';

describe('FaiItem', () => {
  let component: FaiItem;
  let fixture: ComponentFixture<FaiItem>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FaiItem]
    })
    .compileComponents();

    fixture = TestBed.createComponent(FaiItem);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
