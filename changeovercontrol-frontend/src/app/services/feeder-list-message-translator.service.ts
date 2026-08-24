import {inject, Injectable} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';

@Injectable({providedIn: 'root'})
export class FeederListMessageTranslatorService {
  private readonly translateService = inject(TranslateService);

  translateMessage(message: string | undefined): string {
    if (!message) return '-';

    const patterns: Array<{
      regex: RegExp;
      key: string;
      params: (match: RegExpMatchArray) => object;
    }> = [
      {
        regex: /^BOM carregada (.+)$/i,
        key: 'feederListHistory.messages.bomLoaded',
        params: (m) => ({version: this.stripVersionPrefix(m[1])}),
      },
      {
        regex: /^Feeder List gerado versão (.+)$/i,
        key: 'feederListHistory.messages.generated',
        params: (m) => ({version: m[1]}),
      },
      {
        regex: /^Feeder List atualizado para versão (.+)$/i,
        key: 'feederListHistory.messages.updated',
        params: (m) => ({version: m[1]}),
      },
      {
        regex: /^BOM atualizada para (.+)$/i,
        key: 'feederListHistory.messages.bomUpdated',
        params: (m) => ({version: this.stripVersionPrefix(m[1])}),
      },
      {
        regex: /^Work criada com Feeder List versão (.+)$/i,
        key: 'feederListHistory.messages.workCreated',
        params: (m) => ({version: m[1]}),
      },
      {
        regex: /^Alteração no Feeder List$/i,
        key: 'feederListHistory.messages.changed',
        params: () => ({}),
      },
    ];

    for (const pattern of patterns) {
      const match = message.match(pattern.regex);
      if (match) {
        return this.translateService.instant(pattern.key, pattern.params(match));
      }
    }

    return message;
  }

  private stripVersionPrefix(text: string): string {
    return text.replace(/^vers[aã]o\s*/i, '');
  }
}
