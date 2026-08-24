import {ComponentFixture, TestBed} from '@angular/core/testing';
import {Component} from '@angular/core';
import {By} from '@angular/platform-browser';
import {OperatorChecklistHeader} from './operator-checklist-header';
import {AppBreadcrumbComponent} from "../../../../shared/components/app-breadcrumb/app-breadcrumb.component";
import {AppSearchbarComponent} from "../../../../components/app-searchbar/app-searchbar.component";
import {AppTitleComponent} from "../../../../components/app-tittle/app-title.component";

@Component({
  selector: 'app-test-host',
  standalone: true,
  imports: [OperatorChecklistHeader],
  template: `
    <app-operator-checklist-header [(searchTerm)]="hostSearchTerm" />
  `
})
class TestHostComponent {
  hostSearchTerm = '';
}

describe('OperatorChecklistHeader', () => {
  let hostFixture: ComponentFixture<TestHostComponent>;
  let hostComponent: TestHostComponent;
  let component: OperatorChecklistHeader;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      // Importamos o componente e seus sub-componentes para o Shallow Testing
      imports: [
        OperatorChecklistHeader,
        TestHostComponent,
        AppBreadcrumbComponent,
        AppSearchbarComponent,
        AppTitleComponent
      ]
    }).compileComponents();

    hostFixture = TestBed.createComponent(TestHostComponent);
    hostComponent = hostFixture.componentInstance;
    hostFixture.detectChanges();

    const headerDebugElement = hostFixture.debugElement.query(By.directive(OperatorChecklistHeader));
    component = headerDebugElement.componentInstance;
  });

  describe('Sincronização do SearchTerm (Two-way Binding)', () => {
    it('deve atualizar o componente de busca quando o host mudar o valor', () => {
      hostComponent.hostSearchTerm = 'Circuito Impresso';
      hostFixture.detectChanges();

      const searchbarDebugElement = hostFixture.debugElement.query(By.directive(AppSearchbarComponent));
      const searchbarComp = searchbarDebugElement.componentInstance;

      // CORREÇÃO: Adicione os parênteses () para ler o valor do signal/model
      // E garanta que está acessando a propriedade correta do sub-componente
      expect(searchbarComp.searchTerm()).toBe('Circuito Impresso');
      expect(component.searchTerm()).toBe('Circuito Impresso');
    });

    it('deve refletir a mudança do componente de busca de volta para o host', () => {
      const searchbarDebugElement = hostFixture.debugElement.query(By.directive(AppSearchbarComponent));
      const searchbarComp = searchbarDebugElement.componentInstance;

      // Simulamos a atualização do model no sub-componente
      // Se o sub-componente usa model(), usamos .set(). Se usa @Output, usamos .emit()
      searchbarComp.searchTerm.set('Novo Termo');
      hostFixture.detectChanges();

      expect(component.searchTerm()).toBe('Novo Termo');
      expect(hostComponent.hostSearchTerm).toBe('Novo Termo');
    });
  });

  describe('Casos de Borda', () => {
    it('deve manter a integridade com strings vazias', () => {
      // Definimos o valor usando .set()
      component.searchTerm.set('');
      hostFixture.detectChanges();

      const searchbarDebugElement = hostFixture.debugElement.query(By.directive(AppSearchbarComponent));
      const searchbarComp = searchbarDebugElement.componentInstance;

      // CORREÇÃO: Adicione os parênteses () para ler o valor dos sinais
      expect(searchbarComp.searchTerm()).toBe('');
      expect(component.searchTerm()).toBe('');
      expect(hostComponent.hostSearchTerm).toBe('');
    });

    it('deve lidar com caracteres especiais passados pela busca', () => {
      const specialChar = '!@#$%^&*()';
      component.searchTerm.set(specialChar);
      hostFixture.detectChanges();

      // CORREÇÃO: Adicione os parênteses () aqui também
      expect(component.searchTerm()).toBe(specialChar);
      expect(hostComponent.hostSearchTerm).toBe(specialChar);
    });
  });
});
