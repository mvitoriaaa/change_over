import {ComponentFixture, TestBed} from '@angular/core/testing';

import {AppPanelTitle} from './app-panel-title';

describe('AppPanelTitle', () => {
  let component: AppPanelTitle;
  let fixture: ComponentFixture<AppPanelTitle>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppPanelTitle]
    })
    .compileComponents();

    fixture = TestBed.createComponent(AppPanelTitle);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
