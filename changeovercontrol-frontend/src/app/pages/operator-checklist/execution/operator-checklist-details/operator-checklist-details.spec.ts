import {ComponentFixture, TestBed} from '@angular/core/testing';
import {Component, signal} from '@angular/core';
import {By} from '@angular/platform-browser';
import {OperatorChecklistDetails} from './operator-checklist-details';
import {IChecklistExecution} from '../../../../models/checklist-execution';

function createMockChecklistExecution(overrides: Partial<IChecklistExecution> = {}): IChecklistExecution {
  return {
    id: 1,
    workOrder: { priority: 1 } as any,
    checklist: {
      productName: 'Produto Teste',
      partNumber: 'PN-123',
      lineSmt: { name: 'Linha 01' },
      type: 'Single'
    } as any,
    startTime: '2026-01-28T10:00:00Z',
    endTime: null,
    status: 'IN_PROGRESS',
    type: 'Single',
    createdAt: '2026-01-28T08:00:00Z',
    results: [],
    ...overrides
  };
}

@Component({
  selector: 'app-test-host',
  standalone: true,
  imports: [OperatorChecklistDetails],
  template: `
    <app-operator-checklist-details
      [checklistExecution]="checklistExecution()"
      [progressValue]="progressValue()"
      [totalReports]="totalReports()"
      [totalReportsUnsolved]="totalReportsUnsolved()"
      [totalReportsSolved]="totalReportsSolved()"
      [totalOccurrences]="totalOccurrences()"
      [itemsToGo]="itemsToGo()"
    />
  `
})
class TestHostComponent {
  checklistExecution = signal<IChecklistExecution>(createMockChecklistExecution());
  progressValue = signal(50);
  totalReports = signal(10);
  totalReportsUnsolved = signal(3);
  totalReportsSolved = signal(7);
  totalOccurrences = signal(0);
  itemsToGo = signal(5);
}

describe('OperatorChecklistDetails', () => {
  let hostFixture: ComponentFixture<TestHostComponent>;
  let hostComponent: TestHostComponent;
  let component: OperatorChecklistDetails;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TestHostComponent, OperatorChecklistDetails]
    }).compileComponents();

    hostFixture = TestBed.createComponent(TestHostComponent);
    hostComponent = hostFixture.componentInstance;
    hostFixture.detectChanges();

    const debugElement = hostFixture.debugElement.query(By.directive(OperatorChecklistDetails));
    component = debugElement.componentInstance;
  });

  describe('Renderização de Dados Básicos', () => {
    it('deve exibir as informações principais do checklist', () => {
      const compiled = hostFixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Produto Teste');
      expect(compiled.textContent).toContain('PN-123');
      expect(compiled.textContent).toContain('Linha 01');
      expect(compiled.textContent).toContain('Single');
    });

    it('deve exibir "Não informado" quando o nome do produto for nulo', () => {
      const execution = createMockChecklistExecution();
      execution.checklist.productName = null;
      hostComponent.checklistExecution.set(execution);
      hostFixture.detectChanges();

      const compiled = hostFixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('Não informado');
    });
  });

  describe('Datas e Formatação', () => {
    it('deve exibir a data de início formatada', () => {
      const compiled = hostFixture.nativeElement as HTMLElement;
      // Em vez de fixar '10:00', verificamos se o padrão de hora HH:mm existe
      const timePattern = /\d{2}:\d{2}/;
      expect(compiled.textContent).toMatch(timePattern);
      expect(compiled.textContent).toContain('2026');
    });

    it('deve exibir fallback "--/--/----" quando endTime for nulo', () => {
      const compiled = hostFixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('--/--/----');
    });

    it('deve exibir a hora de fim corretamente independente do fuso horário', () => {
      const endTimeMock = '2026-01-28T15:30:00Z';
      const execution = createMockChecklistExecution({ endTime: endTimeMock });

      hostComponent.checklistExecution.set(execution);
      hostFixture.detectChanges();

      const compiled = hostFixture.nativeElement as HTMLElement;

      // Criamos um Date objeto local para saber o que o Pipe DEVERIA exibir
      const expectedDate = new Date(endTimeMock);
      const expectedHours = expectedDate.getHours().toString().padStart(2, '0');
      const expectedMinutes = expectedDate.getMinutes().toString().padStart(2, '0');
      const expectedTimeLabel = `${expectedHours}:${expectedMinutes}`;

      expect(compiled.textContent).toContain(expectedTimeLabel);
    });
  });

  describe('Progresso e Estatísticas', () => {
    it('deve passar o valor correto para o CustomProgressBar', () => {
      const progressBar = hostFixture.debugElement.query(By.css('app-custom-progress-bar'));
      expect(progressBar.componentInstance.value).toBe(50);
    });

    it('deve exibir a contagem de itens restantes', () => {
      hostComponent.itemsToGo.set(15);
      hostFixture.detectChanges();
      const compiled = hostFixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('15 itens restantes');
    });

    it('deve atualizar as ocorrências gerais dinamicamente', () => {
      hostComponent.totalReports.set(100);
      hostComponent.totalReportsUnsolved.set(40);
      hostComponent.totalReportsSolved.set(60);
      hostFixture.detectChanges();

      const compiled = hostFixture.nativeElement as HTMLElement;
      expect(compiled.textContent).toContain('100');
      expect(compiled.textContent).toContain('40');
      expect(compiled.textContent).toContain('60');
    });

    it('não deve contabilizar ocorrências sem resolução como resolvidas', () => {
      hostComponent.totalReports.set(0);
      hostComponent.totalReportsUnsolved.set(0);
      hostComponent.totalReportsSolved.set(0);
      hostComponent.totalOccurrences.set(1);
      hostFixture.detectChanges();

      const total = hostFixture.debugElement.query(By.css('#detail-occurrences-total')).nativeElement as HTMLElement;
      const resolved = hostFixture.debugElement.query(By.css('#detail-occurrences-resolved')).nativeElement as HTMLElement;

      expect(total.textContent).toContain('1');
      expect(resolved.textContent).toContain('0');
    });
  });
});