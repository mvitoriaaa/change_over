import {ChangeDetectionStrategy, Component, computed, effect, inject, signal} from '@angular/core';
import {
  MAT_DIALOG_DATA,
  MatDialogClose,
  MatDialogContent,
  MatDialogRef,
  MatDialogTitle,
} from '@angular/material/dialog';
import {DatePipe} from '@angular/common';
import {MatDivider} from '@angular/material/divider';
import {MatIcon} from '@angular/material/icon';
import {LangService} from '../../services/lang-service';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {Router} from '@angular/router';

interface HistoryItem {
  revisionType: string;
  revisionDate: string;
  sourceOfChange: string;
  user: string;
  changedFields?: Record<string, any>;
  message: string;
}

interface HistoryItemDisplay {
  description: string;
  date: string;
  time: string;
  register: string;
}

export interface DialogData {
  title: string;
  items: any;
  labels?: { [key: string]: string };
  valueTranslations?: { [key: string]: string };
  history: any[];
  loading: boolean;
  ignoredFields: string[];
  historyRoute?: string;
  historyState?: Record<string, string>;
}

interface Detail {
  label: string;
  value: string | number | null;
  rawValue?: any;
  fieldKey?: string;
}

@Component({
  selector: 'app-app-view-details',
  imports: [
    MatDialogTitle,
    MatDialogContent,
    MatDivider,
    MatIcon,
    MatDialogClose,
    TranslatePipe,
  ],
  templateUrl: './app-view-details.html',
  styleUrl: './app-view-details.scss',
  providers: [DatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppViewDetails {

  lang = inject(LangService);
  readonly data = inject<DialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<AppViewDetails>);
  private readonly router = inject(Router);
  protected localItems = signal<any[]>([]);
  private langService = inject(LangService);
  private translate = inject(TranslateService);
  private labelTranslations = signal<{ [key: string]: string }>({});
  private statusTranslations = signal<{ [key: string]: string }>({});

  private readonly ignoredFields = ['id', '_id', 'dataFinalizacao'];

  private readonly labelTranslationKeys: { [key: string]: string } = {
    'wfStatus': 'details.labels.wfStatus',
    'ppidInicial': 'details.labels.initialPpid',
    'ppidFinal': 'details.labels.finalPpid',
    'workOrder': 'details.labels.workOrder',
    'wfExport': 'details.labels.wfExport',
    'woSap': 'details.labels.woSap',
    'woSapNumber': 'details.labels.woSap',
    'woSabreNumber': 'details.labels.woSabre',
    'partNumber': 'details.labels.partNumber',
    'linhaSmt': 'details.labels.smtLine',
    'wfNumber': 'details.labels.wfNumber',
    'bomImport': 'details.labels.bomImport',
    'smtLine': 'details.labels.smtLine',
    'quantity': 'details.labels.quantity',
    'modelName': 'details.labels.product',
    'groups': 'details.labels.group',
    'group': 'details.labels.group',
    'grupo': 'details.labels.group',
    'versaoCarregada': 'details.labels.loadedVersion',
    'dataConclusao': 'details.labels.completionDate',
    'priority': 'details.labels.priority',
    'bomRevision': 'details.labels.bomRevision',
    'boardRevision': 'details.labels.boardRevision',
    'versao': 'details.labels.loadedVersion',
    'version': 'details.labels.loadedVersion',
    'dataCarregamento': 'details.labels.loadingDate',
    'dataEHoraCarregamento': 'details.labels.loadingDateTime',
    'creationDate': 'details.labels.creationDate',
    'feederListGenerated': 'details.labels.feederListGenerated',
    'feederListRevision': 'details.labels.feederListRevision',
    'userCreation': 'details.labels.createdBy',
    'woPriority': 'details.labels.priority',
    'wfVersion': 'details.labels.generatedVersion',
    'wfGenerated': 'details.labels.wfGenerated',
    'trNumber': 'details.labels.trNumber'
  };

  private readonly statusTranslationKeys: { [key: string]: string } = {
    'IN_PROGRESS': 'status.IN_PROGRESS',
    'COMPLETED': 'status.COMPLETED',
    'REJECTED': 'status.REJECTED',
    'CANCELLED': 'status.CANCELLED',
    'NO_STARTED': 'status.NO_STARTED',
    'PARTIAL_DELIVERY': 'status.PARTIAL_DELIVERY',
  };

  constructor() {
    effect(() => {
      this.langService.currentLanguage();
      this.updateTranslations();
    });

    this.initializeData();
    this.updateTranslations();
  }

  private updateTranslations(): void {
    const translatedLabels: { [key: string]: string } = {};
    Object.keys(this.labelTranslationKeys).forEach(key => {
      translatedLabels[key] = this.translate.instant(this.labelTranslationKeys[key]);
    });
    this.labelTranslations.set(translatedLabels);

    const translatedStatuses: { [key: string]: string } = {};
    Object.keys(this.statusTranslationKeys).forEach(key => {
      translatedStatuses[key] = this.translate.instant(this.statusTranslationKeys[key]);
    });
    this.statusTranslations.set(translatedStatuses);
  }

  addItemToList(item: any): void {
    this.localItems.update(currentItems => [...currentItems, item]);
  }

  protected itemDetails = computed<Detail[]>(() => {
    this.langService.currentLanguage();
    this.labelTranslations();
    this.statusTranslations();

    const items = this.localItems();
    if (!items.length) return [];

    const rawDetails: Detail[] = [];
    const item = items[0];

    Object.keys(item).forEach(key => {
      const value = item[key];

      if (this.ignoredFields.includes(key) || value == null || value === '') return;

      const detail: Detail = {
        label: this.translateLabel(key),
        value: this.formatValue(key, value),
        rawValue: value,
        fieldKey: key
      };
      rawDetails.push(detail);
    });

    rawDetails.sort((a, b) => {
      const indexA = this.displayOrder.indexOf(a.label);
      const indexB = this.displayOrder.indexOf(b.label);
      return indexA - indexB;
    });

    return rawDetails;
  });


  private readonly displayOrder: string[] = [''];
  private readonly onlyDate: string[] = ['dataAbertura', 'dataCarregamento', 'createdAt'];
  private readonly dateFields = ['dataConclusao', 'updatedAt', 'creationDate', 'bomImport', 'feederImport', 'wfExport'];

  getLeftItems = computed<Detail[]>(() => {
    const allDetails = this.itemDetails();
    const midPoint = Math.ceil(allDetails.length / 2);
    return allDetails.slice(0, midPoint);
  });

  getRightItems = computed<Detail[]>(() => {
    const allDetails = this.itemDetails();
    const midPoint = Math.ceil(allDetails.length / 2);
    return allDetails.slice(midPoint);
  });


  private translateLabel(key: string): string {
    if (this.data.labels && this.data.labels[key]) {
      return this.data.labels[key];
    }

    const translations = this.labelTranslations();
    if (translations[key]) {
      return translations[key];
    }

    return this.formatKeyToLabel(key);
  }

  private formatKeyToLabel(key: string): string {
    return key
      .replace(/([A-Z])/g, ' $1')
      .replace(/^./, str => str.toUpperCase())
      .trim();
  }

  private formatValue(key: string, value: any): string | number {
    if (this.onlyDate.includes(key) && value != '-') {
      return this.formatDateReactive(value, this.langService.dateFormat());
    }
    if (this.dateFields.includes(key) && value != '-') {
      return this.formatDateWithTimeReactive(value);
    }
    if (typeof value === 'string') {
      if (this.data.valueTranslations && this.data.valueTranslations[value]) {
        return this.data.valueTranslations[value];
      }
      const statusTranslations = this.statusTranslations();
      if (statusTranslations[value]) {
        return statusTranslations[value];
      }
    }

    if (typeof value === 'number') {
      return value;
    }
    return value?.toString() || '-';
  }

  // Métodos de formatação reativa de datas
  private formatDateReactive(date: any, format: string): string {
    if (!date) return '-';
    const pipe = new DatePipe(this.langService.locale());
    return pipe.transform(date, format) || '-';
  }

  private formatDateWithTimeReactive(date: any): string {
    if (!date) return '-';

    const pipe = new DatePipe(this.langService.locale());
    const formattedDate = pipe.transform(date, this.langService.dateFormat());
    const formattedTime = pipe.transform(date, 'HH:mm');

    if (formattedDate && formattedTime) {
      return `${formattedDate} às ${formattedTime}`;
    }

    return date;
  }

  private formatDate(date: any): string | null {
    if (!date) return null;
    const pipe = new DatePipe(this.langService.locale());
    return pipe.transform(date, this.langService.dateFormat());
  }

  private formatTime(date: any): string | null {
    if (!date) return null;
    const pipe = new DatePipe(this.langService.locale());
    return pipe.transform(date, 'HH:mm');
  }

  protected processHistoryItem(item: any): HistoryItemDisplay {
    if (item.eventType && item.eventDate) {
      return {
        description: this.translateHistoryDescription(item.description || ''),
        date: this.formatDate(item.eventDate) || '',
        time: this.formatTime(item.eventDate) || '',
        register: item.register || '',
      };
    }
    return {
      description: this.getRevisionDescription(item),
      date: this.formatDate(item.revisionDate) || '',
      time: this.formatTime(item.revisionDate) || '',
      register: item.register || '',
    };
  }

  private getRevisionDescription(item: HistoryItem): string {
    if (item.message && item.message.trim()) {
      return this.translateHistoryDescription(item.message);
    }
    if (item.changedFields && item.message) {
      return this.translateHistoryDescription(item.message);
    }
    return this.translate.instant('modals.viewDetails.history.changePerformed');
  }

  private initializeData(): void {
    this.handleIgnoredFields();
    this.handleItems();
  }

  private handleIgnoredFields(): void {
    if (!this.data.ignoredFields?.length) {
      return;
    }
    this.ignoredFields.push(...this.data.ignoredFields);
  }

  private handleItems(): void {
    if (!this.data.items) {
      return;
    }
    this.addItemToList(this.data.items);
  }

  private translateHistoryDescription(description: string): string {
    if (!description || !description.trim()) {
      return this.translate.instant('history.changePerformed');
    }

    const normalizedDesc = description.trim();
    const patterns = [
      {
        pattern: /^Prioridade atualizada para (\d+)$/,
        key: 'history.priorityUpdated',
        getParams: (match: RegExpMatchArray) => ({ priority: match[1] })
      },
      {
        pattern: /^W\.F gerada vers(?:ã|a)o (\S+)$/,
        key: 'history.wfGenerated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^W\.F generated version (\S+)$/,
        key: 'history.wfGenerated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^W\.F atualizad[ao] vers(?:ã|a)o (\S+)$/,
        key: 'history.wfUpdated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^W\.F updated version (\S+)$/,
        key: 'history.wfUpdated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^Feeder List Versão (\S+) Gerado$/,
        key: 'history.feederListGenerated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^Feeder List gerad[oa] vers(?:ã|a)o (\S+)$/,
        key: 'history.feederListGenerated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^Feeder List atualizad[oa] para (?:a )?vers(?:ã|a)o (\S+)$/,
        key: 'history.feederListUpdated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^Feeder List updated to version (\S+)$/,
        key: 'history.feederListUpdated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^BOM Versão (\S+) Carregado$/,
        key: 'history.bomLoaded',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^BOM carregad[ao] vers(?:ã|a)o (\S+)$/,
        key: 'history.bomLoaded',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^BOM atualizad[oa] para (?:a )?vers(?:ã|a)o (\S+)$/,
        key: 'history.bomUpdated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^BOM updated to version (\S+)$/,
        key: 'history.bomUpdated',
        getParams: (match: RegExpMatchArray) => ({ version: match[1] })
      },
      {
        pattern: /^Usuário (.+) adicionado ao fluxo$/,
        key: 'history.flowUserAdded',
        getParams: (match: RegExpMatchArray) => ({ register: match[1] })
      },
      {
        pattern: /^Usuário (.+) removido do fluxo$/,
        key: 'history.flowUserRemoved',
        getParams: (match: RegExpMatchArray) => ({ register: match[1] })
      },
      {
        pattern: /^Nome atualizado de '(.+)' para '(.+)'$/,
        key: 'history.flowTitleUpdated',
        getParams: (match: RegExpMatchArray) => ({ old: match[1], new: match[2] })
      },
      {
        pattern: /^Tipo atualizado para (.+)$/,
        key: 'history.flowSequentialUpdated',
        getParams: (match: RegExpMatchArray) => {
          const typeKey = 'history.flowType.' + match[1].toLowerCase();
          const translated = this.translate.instant(typeKey);
          return { type: translated !== typeKey ? translated : match[1] };
        }
      },
      {
        pattern: /^Destino de uso atualizado para '(.+)'$/,
        key: 'history.flowUseToUpdated',
        getParams: (match: RegExpMatchArray) => ({ useTo: match[1] })
      },
      {
        pattern: /^Responsabilidade atualizada para '(.+)'$/,
        key: 'history.flowResponsibilityUpdated',
        getParams: (match: RegExpMatchArray) => ({ responsibility: match[1] })
      },
      {
        pattern: /^Posição atualizada para (.+)$/,
        key: 'history.flowPositionUpdated',
        getParams: (match: RegExpMatchArray) => ({ position: match[1] })
      },
      {
        pattern: /^Tempo de espera atualizado para (\d+) minuto\(s\)$/,
        key: 'history.flowDelayUpdated',
        getParams: (match: RegExpMatchArray) => ({ minutes: match[1] })
      },
      {
        pattern: /^WO status alterado para (.+)$/,
        key: 'history.workOrderStatusChanged',
        getParams: (match: RegExpMatchArray) => {
          const ptToInternalKey: Record<string, string> = {
            'Em Andamento': 'IN_PROGRESS',
            'Concluído': 'COMPLETED',
            'Cancelado': 'CANCELLED',
          };
          const internalKey = ptToInternalKey[match[1]];
          const translated = internalKey
            ? this.translate.instant('status.' + internalKey)
            : match[1];
          return { status: translated };
        }
      },
    ];

    for (const pattern of patterns) {
      const match = normalizedDesc.match(pattern.pattern);
      if (match) {
        const params = pattern.getParams(match);
        return this.translate.instant(pattern.key, params);
      }
    }
    const simpleMessages: { [key: string]: string } = {
      'W.O. criada': 'history.workOrderCreated',
      'W.O. Cancelada': 'history.workOrderCancelled',
      'Alteração na WorkOrder': 'history.workOrderChanged',
      'Fluxo de aprovação criado': 'history.flowCreated',
      'Fluxo de aprovação removido': 'history.flowRemoved',
      'Fluxo de aprovação atualizado': 'history.flowUpdated',
      'Fluxo de aprovação ativado': 'history.flowEnabled',
      'Fluxo de aprovação desativado': 'history.flowDisabled',
      'Membro do fluxo atualizado': 'history.flowMemberUpdated',
    };
    if (simpleMessages[normalizedDesc]) {
      return this.translate.instant(simpleMessages[normalizedDesc]);
    }

    return normalizedDesc;
  }

  navigateToHistory(): void {
    if (!this.data.historyRoute) return;
    this.dialogRef.close();
    this.router.navigate([this.data.historyRoute], {state: this.data.historyState ?? {}});
  }

  protected readonly close = close;
}
