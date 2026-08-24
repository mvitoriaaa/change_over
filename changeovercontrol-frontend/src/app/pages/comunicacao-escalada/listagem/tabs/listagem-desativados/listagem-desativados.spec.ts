import {ComponentFixture, TestBed} from '@angular/core/testing';

import {ListagemDesativados} from './listagem-desativados';

describe('ListagemDesativados', () => {
  let component: ListagemDesativados;
  let fixture: ComponentFixture<ListagemDesativados>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListagemDesativados]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ListagemDesativados);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
