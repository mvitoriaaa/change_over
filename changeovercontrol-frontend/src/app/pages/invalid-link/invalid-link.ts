import {ChangeDetectionStrategy, Component} from '@angular/core';
import {NgOptimizedImage} from '@angular/common';
import {RouterLink} from '@angular/router';
import {MatIconModule} from '@angular/material/icon';
import {MatButtonModule} from '@angular/material/button';
import {TranslatePipe} from '@ngx-translate/core';
import {AppLanguageButton} from '../../components/app-language-button/app-language-button';

@Component({
  selector: 'app-invalid-link',
  standalone: true,
  imports: [NgOptimizedImage, RouterLink, MatIconModule, MatButtonModule, TranslatePipe, AppLanguageButton],
  templateUrl: './invalid-link.html',
  styleUrl: './invalid-link.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class InvalidLinkComponent {
  // private readonly route = inject(ActivatedRoute);

  readonly titleKey: string;

  constructor() {
    // const context = this.route.snapshot.queryParamMap.get('context');
    this.titleKey = 'invalidLink.titleDefault';

    // switch (context) {
    //   case 'password':
    //   case 'signup':
    //   case 'reset-password':
    //     this.titleKey = 'invalidLink.titlePassword';
    //     break;
    //   case 'notification':
    //     this.titleKey = 'invalidLink.titleNotification';
    //     break;
    //   default:
    //     this.titleKey = 'invalidLink.titleDefault';
    // }
  }
}
