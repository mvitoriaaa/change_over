import {Component, inject} from '@angular/core';
import {MatButtonModule} from '@angular/material/button';
import {MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {TranslatePipe} from '@ngx-translate/core';

@Component({
  selector: 'dialog-overview-example-dialog',
  standalone: true,
  styleUrl: 'dialog.scss',
  templateUrl: 'dialog.html',
  imports: [
    MatButtonModule,
    MatDialogContent,
    TranslatePipe,
  ],
})
export class Dialog {
  readonly dialogRef = inject(MatDialogRef<Dialog>);

  onNoClick(): void {
    this.dialogRef.close(false);
  }

  onYesClick(): void {
    this.dialogRef.close(true);
  }

}
