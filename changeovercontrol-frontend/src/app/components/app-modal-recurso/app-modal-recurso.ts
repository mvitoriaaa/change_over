import {Component, computed, inject, signal} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatIconButton} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {FormControl, FormsModule, ReactiveFormsModule} from '@angular/forms';
import {A11yModule} from '@angular/cdk/a11y';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppButtonComponent} from '../app-button/app-button.component';
import {NotificationService} from '../../services/notification-service';
import {GenericDropdownComponent} from '../../shared/filter/generic-dropdown/generic-dropdown';
import {ResourceCategory, resourceCategoryOptions} from '../../shared/enums/resource-category';

export interface ModalRecursoData {
  id?: number;
  description?: string;
  category?: ResourceCategory;
}

@Component({
  selector: 'app-modal-recurso',
  imports: [
    AppButtonComponent,
    MatFormFieldModule,
    MatInputModule,
    MatIconButton,
    MatIconModule,
    FormsModule,
    ReactiveFormsModule,
    A11yModule,
    TranslatePipe,
    MatDialogActions,
    MatDialogContent,
    GenericDropdownComponent,
  ],
  templateUrl: './app-modal-recurso.html',
  styleUrl: './app-modal-recurso.scss',
})
export class AppModalRecurso {
  private readonly dialogRef = inject(MatDialogRef<AppModalRecurso>);
  private readonly toast = inject(NotificationService);
  private readonly translate = inject(TranslateService);
  readonly data = inject<ModalRecursoData>(MAT_DIALOG_DATA);

  readonly descricao = signal(this.data.description ?? '');
  readonly categoryControl = new FormControl<ResourceCategory | null>(this.data.category ?? null);
  readonly isEdit = !!this.data.id;

  private readonly langChange = toSignal(this.translate.onLangChange, {initialValue: null});
  private readonly categoria = toSignal(this.categoryControl.valueChanges, {initialValue: this.categoryControl.value});

  protected readonly categoryOptions = computed(() => {
    this.langChange();
    return resourceCategoryOptions(this.translate);
  });

  readonly canSave = computed(() => {
    const value = this.descricao().trim();
    const category = this.categoria();
    if (!value || !category) return false;
    if (this.isEdit) {
      return value !== (this.data.description ?? '').trim() || category !== (this.data.category ?? null);
    }
    return true;
  });

  save(): void {
    this.dialogRef.close({
      description: this.descricao().trim(),
      category: this.categoryControl.value,
    });
  }

  cancel(): void {
    this.toast.showInfo(this.translate.instant('messages.success.recursoCancelled'));
    this.dialogRef.close();
  }
}
