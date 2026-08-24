import {Component, inject} from '@angular/core';
import {MatDialogActions, MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {MatIconModule} from '@angular/material/icon';
import {AppTitleComponent} from '../app-tittle/app-title.component';
import {AppButtonComponent} from '../app-button/app-button.component';
import {TranslatePipe} from '@ngx-translate/core';

interface RoleEntry {
  nameKey: string;
  permissionKeys: string[];
}

@Component({
  selector: 'app-papeis-info',
  standalone: true,
  imports: [
    AppTitleComponent,
    AppButtonComponent,
    MatDialogContent,
    MatDialogActions,
    MatIconModule,
    TranslatePipe,
  ],
  templateUrl: './app-papeis-info.html',
  styleUrl: './app-papeis-info.scss',
})
export class AppPapeisInfo {
  private readonly dialogRef = inject(MatDialogRef<AppPapeisInfo>);

  readonly roles: RoleEntry[] = [
    {
      nameKey: 'users.cadastro.rolesDescription.operatorName',
      permissionKeys: [
        'users.cadastro.rolesDescription.operatorItem3',
        'users.cadastro.rolesDescription.operatorItem5',
        'users.cadastro.rolesDescription.operatorItem6',
        'users.cadastro.rolesDescription.operatorItem7',
        'users.cadastro.rolesDescription.operatorItem8',
        'users.cadastro.rolesDescription.operatorItem9',
      ],
    },
    {
      nameKey: 'users.cadastro.rolesDescription.technicianName',
      permissionKeys: [
        'users.cadastro.rolesDescription.technicianItem1',
        'users.cadastro.rolesDescription.technicianItem3',
        'users.cadastro.rolesDescription.technicianItem4',
      ],
    },
    {
      nameKey: 'users.cadastro.rolesDescription.coordinatorName',
      permissionKeys: [
        'users.cadastro.rolesDescription.coordinatorItem1',
        'users.cadastro.rolesDescription.coordinatorItem2',
        'users.cadastro.rolesDescription.coordinatorItem3',
        'users.cadastro.rolesDescription.coordinatorItem5',
      ],
    },
    {
      nameKey: 'users.cadastro.rolesDescription.managerName',
      permissionKeys: [
        'users.cadastro.rolesDescription.managerItem1',
      ],
    },
    {
      nameKey: 'users.cadastro.rolesDescription.adminName',
      permissionKeys: [
        'users.cadastro.rolesDescription.adminItem1',
      ],
    },
  ];

  onClose(): void {
    this.dialogRef.close();
  }
}
