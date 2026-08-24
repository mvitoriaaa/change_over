import {Component, inject} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {LangService} from '../../services/lang-service';

@Component({
  selector: 'app-language-button',
  standalone: true,
  imports: [MatButtonModule],
  templateUrl: './app-language-button.html',
  styleUrl: './app-language-button.scss',
})
export class AppLanguageButton {
  private langService = inject(LangService);

  onLanguageClick(): void {
    this.langService.toggleLanguage();
  }

  getLanguageButtonText(): string {
    return this.langService.getLanguageButtonText();
  }

  getLanguageIcon(): string {
    switch (this.langService.currentLanguage()) {
      case 'pt':
        return 'assets/icons/pt-br.png';
      case 'en':
        return 'assets/icons/en-us.png';
      default:
        return 'assets/icons/pt-br.png';
    }
  }
}
