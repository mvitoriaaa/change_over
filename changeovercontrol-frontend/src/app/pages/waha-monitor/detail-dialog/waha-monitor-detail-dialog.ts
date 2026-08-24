import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogClose, MatDialogContent, MatDialogTitle} from '@angular/material/dialog';
import {MatDivider} from '@angular/material/divider';
import {MatIcon} from '@angular/material/icon';
import {DatePipe} from '@angular/common';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {WhatsappFormatPipe} from '../../../shared/pipes/whatsapp-format.pipe';
import {WahaAlertLog} from '../../../services/waha-monitor.service';

@Component({
  selector: 'app-waha-monitor-detail-dialog',
  standalone: true,
  imports: [
    MatDialogTitle,
    MatDialogContent,
    MatDialogClose,
    MatDivider,
    MatIcon,
    DatePipe,
    WhatsappFormatPipe,
    TranslatePipe,
  ],
  templateUrl: './waha-monitor-detail-dialog.html',
  styleUrl: './waha-monitor-detail-dialog.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WahaMonitorDetailDialog {
  readonly log = inject<WahaAlertLog>(MAT_DIALOG_DATA);
  private readonly translate = inject(TranslateService);

  get statusLabel(): string {
    return this.translate.instant(`wahaMonitor.table.status.${this.log.status.toLowerCase()}`);
  }

  get messageSectionLabel(): string {
    return this.translate.instant(
      this.log.status === 'SENT'
        ? 'wahaMonitor.table.detail.messageSent'
        : 'wahaMonitor.table.detail.messageNotSent'
    );
  }

  get errorSectionLabel(): string {
    return this.translate.instant(
      this.log.status === 'SKIPPED'
        ? 'wahaMonitor.table.detail.reason'
        : 'wahaMonitor.table.detail.error'
    );
  }
}
