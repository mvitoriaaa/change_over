import {
  Component,
  computed,
  DestroyRef,
  inject,
  Inject,
  OnDestroy,
  OnInit,
  signal,
  WritableSignal
} from '@angular/core';
import {AppTitleComponent} from '../app-tittle/app-title.component';
import {MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef} from '@angular/material/dialog';
import {MatIcon} from '@angular/material/icon';
import {AppButtonComponent} from '../app-button/app-button.component';
import {FormBuilder, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {FlowRegistrationResponse, FlowResponse} from '../../services/flow-service';
import {AppSubtitleFilter} from '../app-subtitle-filter/app-subtitle-filter';
import {FilterPeriod, PeriodData} from '../../shared/filter/filter-period/filter-period';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';
import {MatInput, MatLabel} from '@angular/material/input';
import {FlowConfig} from '../../pages/comunicacao-escalada/flow-config';
import {MatFormFieldModule} from '@angular/material/form-field';
import {User, UserService} from '../../services/user-service';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {debounceTime, distinctUntilChanged, skip, switchMap} from 'rxjs/operators';
import {catchError, of} from 'rxjs';
import {NotificationService} from '../../services/notification-service';
import {AuthService} from '../../services/auth.service';
import {
  AbsenceRequestWithRegistrations,
  AbsenceResponseUpdate,
  AbsenceSignService
} from '../../services/absence-sign-service';
import {PhoneMaskPipe} from '../../shared/pipes/phone-mask-pipe';
import {GenericDropdownComponent} from '../../shared/filter/generic-dropdown/generic-dropdown';

interface SignalAbsenceDialogData {
  flow: FlowResponse
}

@Component({
  selector: 'app-app-signal-absence',
  imports: [
    AppTitleComponent,
    MatIcon,
    AppButtonComponent,
    MatDialogActions,
    MatDialogContent,
    ReactiveFormsModule,
    AppSubtitleFilter,
    TranslatePipe,
    MatFormFieldModule,
    MatInput,
    MatLabel,
    FilterPeriod,
    GenericDropdownComponent,
  ],
  providers: [PhoneMaskPipe],
  templateUrl: './app-signal-absence.html',
  styleUrl: './app-signal-absence.scss',
})
export class AppSignalAbsence implements OnInit, OnDestroy {
  constructor(
    private dialogRef: MatDialogRef<AppSignalAbsence>,
    @Inject(MAT_DIALOG_DATA) public data: SignalAbsenceDialogData,
  ) {
    this.initializeForm();

    const flowRegistration = data.flow?.registration;
    const loggedUser = this._authService.getLoggedUser();

    this.findAndSetCurrentEmployee(flowRegistration, loggedUser);

    // Notifica o signal do form sempre que o status mudar,
    // permitindo que o computed isSaveDisabled reaja corretamente.
    this.form().statusChanges.pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => this.form.update(f => f));

    // Atualiza o celular quando um substituto é selecionado no dropdown.
    this.form().get('formAux.substituteEmployeeRegistrationNumber')?.valueChanges.pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe((registrationNumber) => {
      const user = this.substituteUsers().find(u => u.registrationNumber === registrationNumber);
      this.form().get('formAux.substituteEmployeeCorporateCellPhone')?.enable({emitEvent: false});
      this.form().get('formAux.substituteEmployeeCorporateCellPhone')?.setValue(
        user?.corporatePhoneNumber ? this.phoneMask.transform(user.corporatePhoneNumber) : null,
        {emitEvent: false}
      );
      this.form().get('formAux.substituteEmployeeCorporateCellPhone')?.disable({emitEvent: false});
      this.form.update(f => f);
    });

    // Busca debounced de usuários substitutos conforme o usuário digita no dropdown.
    toObservable(this.substituteSearchInput)
      .pipe(
        skip(1),
        debounceTime(700),
        distinctUntilChanged(),
        switchMap((keyword) => {
          if (!keyword?.trim()) {
            this.substituteUsers.set([]);
            this.isLoadingSubstitutes.set(false);
            return of(null);
          }
          this.isLoadingSubstitutes.set(true);
          return this.userService.getAllUsers(keyword.trim(), undefined, undefined, 0, 3).pipe(
            catchError(() => {
              this.isLoadingSubstitutes.set(false);
              return of(null);
            })
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((page) => {
        if (page) {
          this.substituteUsers.set(page.content);
        }
        this.isLoadingSubstitutes.set(false);
      });
  }

  ngOnInit() {
  }

  ngOnDestroy() {
  }

  private readonly userService = inject(UserService);
  private readonly _fb = inject(FormBuilder);
  private readonly _authService: AuthService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly toastService = inject(NotificationService);
  private readonly absenceSignService = inject(AbsenceSignService);
  private readonly phoneMask = inject(PhoneMaskPipe);
  private readonly translate = inject(TranslateService);

  form!: WritableSignal<FormGroup>;
  config!: FlowConfig;

  substituteUsers = signal<User[]>([]);
  isLoadingSubstitutes = signal(false);
  private readonly substituteSearchInput = signal('');
  readonly substituteBindLabel = (user: User) => `${user.registrationNumber} - ${user.fullName}`;

  minDate = signal((() => {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    return tomorrow;
  })());
  showClearButton = signal(true)
  disabledDateRange = signal(false)
  selectedPeriodData = signal<PeriodData>({});
  hasAnyAbsence = signal(false)
  isSubstituteView = signal(false)

  isSaveDisabled = computed(() => {
    if (this.isSubstituteView()) return true;
    return this.form().invalid;
  });

  private initializeForm(): void {
    const fg = this._fb.group({
      absenceId: [null],
      currentEmployeeFullName: [null, [Validators.required]],
      currentEmployeeRegistrationNumber: [null, [Validators.required]],
      currentEmployeeId: [null, [Validators.required]],
      startDate: [null, [Validators.required]],
      endDate: [null, [Validators.required]],
      formAux: this._fb.group({
        substituteEmployeeRegistrationNumber: [null, [Validators.required]],
        substituteEmployeeCorporateCellPhone: [null],
      }),
    });

    this.form = signal(fg, {equal: () => false});
    this.disableAutoFilledFields();
  }

  private disableAutoFilledFields(): void {
    this.form().get('currentEmployeeFullName')?.disable();
    this.form().get('formAux.substituteEmployeeCorporateCellPhone')?.disable();
  }

  closeModal(): void {
    this.dialogRef.close();
  }

  onSubstituteSearchChange(term: string): void {
    this.form().patchValue({
      formAux: {
        substituteEmployeeRegistrationNumber: null,
        substituteEmployeeCorporateCellPhone: null
      }
    }, {emitEvent: false});
    this.form.update(f => f);

    this.substituteSearchInput.set(term);
  }

  onSave(): void {
    if (this.form().invalid) {
      this.form().markAllAsTouched();
      return;
    }

    const form = this.form().getRawValue();

    const startDate = new Date(form['startDate']).setHours(0, 0, 0, 0);

    if (startDate <= new Date().setHours(0, 0, 0, 0)) {
      this.toastService.showWarning("Por favor, selecione uma data futura");
      return;
    }

    const substituteRegistration = form['formAux']['substituteEmployeeRegistrationNumber'];
    if (form['currentEmployeeRegistrationNumber'] === substituteRegistration) {
      this.toastService.showWarning("O titular não pode ser o substituto.");
      return;
    }

    if (this.hasAnyAbsence() && form.absenceId) {
      this.updateAbsence(form);
    } else {
      this.createAbsence(form);
    }
  }

  private createAbsence(form: any): void {
    const payload: AbsenceRequestWithRegistrations = {
      ...this.preparePayload(form),
      registrationId: form['currentEmployeeId']
    };

    this.absenceSignService.createAbsenceSign(payload).subscribe({
      next: () => {
        this.toastService.showSuccess(this.translate.instant('messages.success.signalAbsenceSaved'));
        this.dialogRef.close();
      },
      error: () => {
        this.toastService.showError(this.translate.instant('messages.success.signalAbsenceSavedFailed'));
        this.dialogRef.close();
      }
    });
  }

  private updateAbsence(form: any): void {
    const payload: AbsenceResponseUpdate = {
      ...this.preparePayload(form),
      id: form['absenceId']
    };

    this.absenceSignService.updateAbsenceSign(form['absenceId'], payload).subscribe({
      next: () => {
        this.toastService.showSuccess(this.translate.instant('messages.success.signalAbsenceUpdated'));
        this.dialogRef.close();
      },
      error: () => {
        this.toastService.showError(this.translate.instant('messages.success.signalAbsenceUpdatedFailed'))
        this.dialogRef.close();
      }
    });
  }

  private preparePayload(form: any) {
    const formatDate = (date: Date) => date.toISOString().split('T')[0];
    return {
      startDate: formatDate(form['startDate']),
      endDate: formatDate(form['endDate']),
      temporaryRegistrationsNumbers: [form['formAux']['substituteEmployeeRegistrationNumber']]
    };
  }

  private findAndSetCurrentEmployee(
    flowRegistration: FlowRegistrationResponse[] | undefined,
    loggedUser: User | null
  ): void {
    if (!flowRegistration || !loggedUser) return;

    const currentEmployeeAbsence = flowRegistration
      .find((item) => item.user?.registrationNumber === loggedUser.registrationNumber);

    if (currentEmployeeAbsence) {
      this.form().patchValue({
        currentEmployeeFullName: `${loggedUser.registrationNumber} - ${loggedUser.fullName}`,
        currentEmployeeRegistrationNumber: loggedUser.registrationNumber,
        currentEmployeeId: currentEmployeeAbsence.id
      });
      this.hasAnyAbsenceValid(currentEmployeeAbsence);
    } else {
      const substituteEmployeeAbsence = flowRegistration
        .find(item =>
          item.absenceSigns?.some(
            abs => abs.temporaryRegistrations
              .some(reg => reg.user?.registrationNumber === loggedUser.registrationNumber)
          )
        );

      if (substituteEmployeeAbsence) {
        this.form().patchValue({
          currentEmployeeFullName: `${substituteEmployeeAbsence.user?.registrationNumber} - ${substituteEmployeeAbsence.user?.fullName}`,
          currentEmployeeRegistrationNumber: substituteEmployeeAbsence.user?.registrationNumber,
          currentEmployeeId: substituteEmployeeAbsence.id
        });
        this.hasAnyAbsenceValid(substituteEmployeeAbsence);
        this.form().get('formAux.substituteEmployeeRegistrationNumber')?.disable({emitEvent: false});
        this.showClearButton.set(false);
        this.disabledDateRange.set(true);
        this.isSubstituteView.set(true);
      }
    }
  }

  private hasAnyAbsenceValid(flowRegistrationResponse: FlowRegistrationResponse): void {
    const today = new Date().setHours(0, 0, 0, 0);

    const validAbsence = flowRegistrationResponse.absenceSigns?.find(absence => {
      const endDate = new Date(absence.endDate).setHours(0, 0, 0, 0);
      return endDate >= today;
    });

    if (validAbsence) {
      this.hasAnyAbsence.set(true);

      const substituteUser: User = validAbsence.temporaryRegistrations[0].user;
      this.substituteUsers.set([substituteUser]);

      this.selectedPeriodData.set({
        startDate: new Date(validAbsence.startDate),
        endDate: new Date(validAbsence.endDate)
      });

      this.form().patchValue({
        absenceId: validAbsence.id,
        startDate: new Date(validAbsence.startDate),
        endDate: new Date(validAbsence.endDate),
        formAux: {
          substituteEmployeeRegistrationNumber: substituteUser.registrationNumber,
          substituteEmployeeCorporateCellPhone: this.phoneMask.transform(substituteUser.corporatePhoneNumber ?? '')
        }
      }, {emitEvent: false});
      this.form.update(f => f);

      const startAbsenceDate = new Date(validAbsence.startDate).setHours(0, 0, 0, 0);

      if (startAbsenceDate <= today && today <= new Date(validAbsence.endDate).setHours(0, 0, 0, 0)) {
        this.form().get('formAux.substituteEmployeeRegistrationNumber')?.disable({emitEvent: false});
        this.showClearButton.set(false);
        this.disabledDateRange.set(true);
        this.isSubstituteView.set(true);
      }

    } else {
      this.hasAnyAbsence.set(false);
      this.form().patchValue({absenceId: null}, {emitEvent: false});

      const lastAbsenceSign = flowRegistrationResponse.absenceSigns?.at(-1);

      if (lastAbsenceSign) {
        const substituteUser: User = lastAbsenceSign.temporaryRegistrations[0].user;
        this.substituteUsers.set([substituteUser]);

        this.selectedPeriodData.set({
          startDate: new Date(lastAbsenceSign.startDate),
          endDate: new Date(lastAbsenceSign.endDate)
        });

        this.form().patchValue({
          absenceId: lastAbsenceSign.id,
          startDate: new Date(lastAbsenceSign.startDate),
          endDate: new Date(lastAbsenceSign.endDate),
          formAux: {
            substituteEmployeeRegistrationNumber: substituteUser.registrationNumber,
            substituteEmployeeCorporateCellPhone: this.phoneMask.transform(substituteUser.corporatePhoneNumber ?? '')
          }
        }, {emitEvent: false});
        this.form.update(f => f);
      }
    }
  }

  onPeriodDataChange(periodData: PeriodData): void {
    this.selectedPeriodData.set(periodData);

    this.form().patchValue({
      startDate: periodData.startDate,
      endDate: periodData.endDate
    });
  }
}
