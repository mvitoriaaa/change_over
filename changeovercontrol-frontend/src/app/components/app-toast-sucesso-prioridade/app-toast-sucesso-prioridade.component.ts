import {Component, inject} from '@angular/core';
import {CommonModule} from '@angular/common';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {MAT_SNACK_BAR_DATA, MatSnackBarRef} from '@angular/material/snack-bar';

export interface ToastSuccessData {
  message: string;
}

@Component({
  selector: 'app-toast-sucesso-prioridade',
  standalone: true,
  imports: [
    CommonModule,
    MatIconModule,
    MatButtonModule
  ],
  templateUrl: './app-toast-sucesso-prioridade.component.html',
  styleUrls: ['./app-toast-sucesso-prioridade.component.scss']
})
export class AppToastSucessoPrioridadeComponent {
  public snackBarRef = inject(MatSnackBarRef);
  public data: ToastSuccessData = inject(MAT_SNACK_BAR_DATA);
}
