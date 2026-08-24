import {ComponentFixture, TestBed} from '@angular/core/testing';

import {ListagemAtivados} from './listagem-ativados';

describe('ListagemAtivados', () => {
  let component: ListagemAtivados;
  let fixture: ComponentFixture<ListagemAtivados>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListagemAtivados]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ListagemAtivados);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
