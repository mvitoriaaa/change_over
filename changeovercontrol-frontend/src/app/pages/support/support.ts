import {ChangeDetectionStrategy, Component, computed, inject, OnInit, signal, WritableSignal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormControl, FormGroup, NonNullableFormBuilder, ReactiveFormsModule, Validators} from '@angular/forms';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatSelectModule} from '@angular/material/select';
import {MatButtonModule} from '@angular/material/button';
import {MatIconModule} from '@angular/material/icon';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {AppBreadcrumbComponent, BreadcrumbItem} from '../../shared/components/app-breadcrumb/app-breadcrumb.component';
import {AppTitleComponent} from '../../components/app-tittle/app-title.component';
import {AppButtonComponent} from '../../components/app-button/app-button.component';
import {AppPanelTitle} from '../../shared/components/app-panel-title/app-panel-title';
import {NotificationService} from '../../services/notification-service';
import {AuthService} from '../../services/auth.service';


import {ZammadService} from '../../services/zammad/zammad-service';

interface CategoryOption {
  key: string;
  labelKey: string;
  descKey: string;
}

export interface SupportFormControls {
  userName: FormControl<string>;
  category: FormControl<string>;
  description: FormControl<string>;
  attachment: FormControl<File | null>;
}

@Component({
  selector: 'app-support',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    TranslatePipe,
    AppBreadcrumbComponent,
    AppTitleComponent,
    AppButtonComponent,
    AppPanelTitle,
  ],
  templateUrl: './support.html',
  styleUrl: './support.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Support implements OnInit {
  private _fb = inject(NonNullableFormBuilder);
  private readonly notificationService = inject(NotificationService);
  private readonly _authService: AuthService = inject(AuthService);
  protected readonly _descriptionMinLength = 20;
  private readonly _translate = inject(TranslateService);


  private readonly zammadService = inject(ZammadService);

  uploadedFile = signal<any>(null);
  isSubmitting = signal<boolean>(false);

  breadcrumbs = signal<BreadcrumbItem[]>([{label: 'support.breadcrumb'}]);
  pageTitle = computed(() => 'support.pageTitle');

  protected readonly supportForm: WritableSignal<FormGroup<SupportFormControls>> = signal(
    this._fb.group<SupportFormControls>({
      userName: this._fb.control({value: this._authService.getUserName(), disabled: true}),
      category: this._fb.control('', [Validators.required, (control: any) => control.value === '' ? {invalidCategory: true} : null]),
      description: this._fb.control('', [Validators.required, Validators.minLength(this._descriptionMinLength)]),
      attachment: this._fb.control<File | null>(null)
    })
  );

  protected readonly categories: CategoryOption[] = [
    {
      key: '',
      labelKey: 'support.categories.emptyLabel',
      descKey: 'support.categories.emptyDescription'
    },
    {
      key: 'bug',
      labelKey: 'support.categories.bugLabel',
      descKey: 'support.categories.bugDescription'
    },
    {
      key: 'improvement',
      labelKey: 'support.categories.improvementLabel',
      descKey: 'support.categories.improvementDescription'
    },
    {
      key: 'unavailability',
      labelKey: 'support.categories.unavailabilityLabel',
      descKey: 'support.categories.unavailabilityDescription'
    },
    {
      key: 'other',
      labelKey: 'support.categories.otherLabel',
      descKey: 'support.categories.otherDescription'
    },
  ];

  ngOnInit(): void {
  }

  getSelectedCategoryDesc(): string {
    const selected = this.categories.find(c => c.key === this.supportForm().get('category')?.value);
    return selected?.descKey || '';
  }

  onFileSelected(event: any): void {
    const files = event.target?.files;
    if (files && files.length > 0) {
      const file = files[0];
      this.uploadedFile.set(file);
      this.supportForm().patchValue({attachment: file});
    }
  }

  removeFile(): void {
    this.uploadedFile.set(null);
    this.supportForm().patchValue({
      attachment: null
    });
  }

  async submitTicket(): Promise<void> {
    if (this.supportForm().invalid) {
      this.notificationService.showError(
        this._translate.instant('support.messages.formInvalid')
      );
      return;
    }

    this.isSubmitting.set(true);

    try {
      const categoryKey = this.supportForm().controls.category.value;

      const categoryLabel = this._translate.instant(
        this.categories.find(c => c.key === categoryKey)?.labelKey ?? categoryKey
      );

      const description = this.supportForm().controls.description.value;

      // console.log('categoryKey', categoryKey);
      // console.log('categoryLabel', categoryLabel);

      const title = `[${categoryLabel}] Solicitação de Suporte`;
      // console.log('TITLE ENVIADO:', title)

      const response = await this.zammadService.createTicket({
        name: this._authService.getUserName(),
        email: this._authService.getUserEmail(),
        title,
        body: description,
        sistema_origem: 'ChangeOver',
        attachment: this.supportForm().controls.attachment.value
      });


      // console.log("responde", response);

      this.notificationService.showSuccess(
        this._translate.instant('support.messages.success')
      );

      // console.log('Ticket criado:', response.ticket);

      this.supportForm().reset({
        userName: this._authService.getUserName(),
        category: '',
        description: '',
        attachment: null
      });

      this.uploadedFile.set(null);
    } catch (error: any) {
      console.error(error);

      this.notificationService.showError(
        this._translate.instant('support.messages.error')
      );
    } finally {
      this.isSubmitting.set(false);
    }
  }
}
