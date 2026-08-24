import {inject, Pipe, PipeTransform} from '@angular/core';
import {DomSanitizer, SafeHtml} from '@angular/platform-browser';

@Pipe({name: 'whatsappFormat', standalone: true})
export class WhatsappFormatPipe implements PipeTransform {
  private readonly sanitizer = inject(DomSanitizer);

  transform(value: string | null | undefined): SafeHtml {
    if (!value) return this.sanitizer.bypassSecurityTrustHtml('<span class="wapp-empty">(sem mensagem registrada)</span>');

    const html = value
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/\*(?!\s)(.+?)(?<!\s)\*/g, '<strong>$1</strong>')
      .replace(/_(?!\s)(.+?)(?<!\s)_/g, '<em>$1</em>')
      .replace(/~(?!\s)(.+?)(?<!\s)~/g, '<s>$1</s>')
      .replace(/`([^`]+)`/g, '<code>$1</code>')
      .replace(/\n/g, '<br>');

    return this.sanitizer.bypassSecurityTrustHtml(html);
  }
}
