import {Component, inject} from '@angular/core';
import {ActivatedRoute} from '@angular/router';
import {TranslatePipe} from '@ngx-translate/core';
import {Tag} from 'primeng/tag';

@Component({
  selector: 'app-manual',
  standalone: true,
  imports: [TranslatePipe, Tag],
  templateUrl: './manual.html',
  styleUrl: './manual.scss',
  host: {'[class.fullscreen]': 'fullscreen'},
})
export class ManualPage {
  // true na rota pública (/manual) → capa em tela cheia, sem margem inferior
  readonly fullscreen = !!inject(ActivatedRoute).snapshot.data['fullscreen'];
  readonly version = 'v 1.0';
  readonly roles = [
    { label: 'manual.cover.roleOperator', color: '#00A6D6' },
    { label: 'manual.cover.roleTechnician', color: '#10B981' },
    { label: 'manual.cover.roleAdmin', color: '#7C3AED' },
    { label: 'manual.cover.roleManager', color: '#F59E0B' },
    { label: 'manual.cover.roleSuperAdmin', color: '#BE185D' },
  ];

  tagPt(color: string) {
    return {
      root: {
        class: 'role-badge',
        style: {
          '--badge-hover': color,
          background: '#ffffff',
          border: '1.8px solid transparent',
          boxSizing: 'border-box',
          color: '#060E29',
          width: 'clamp(102px, 8vw, 125px)',
          height: 'clamp(32px, 2.2vw, 40px)',
          justifyContent: 'center',
          padding: '0 12px',
          fontSize: 'clamp(11px, 0.78vw, 15px)',
          fontWeight: '500',
          fontFamily: "'General-Sans', sans-serif",
          borderRadius: '999px',
          transition: 'all 0.2s ease',
          cursor: 'pointer',
        }
      }
    };
  }
}
