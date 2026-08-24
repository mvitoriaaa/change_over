import {
  Component,
  inject,
  input,
  InputSignal,
  model,
  ModelSignal,
  OnDestroy,
  OnInit,
  output,
  OutputEmitterRef,
  signal
} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormControl, FormGroup, ReactiveFormsModule, Validators} from "@angular/forms";
import {merge, Subscription} from 'rxjs';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';

import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatIconModule} from '@angular/material/icon';

@Component({
  selector: 'app-form-password',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    TranslatePipe,
  ],
  templateUrl: './app-form-password.html',
  styleUrl: './app-form-password.scss'
})
export class FormPassword implements OnInit, OnDestroy {
  public readonly onSubmit: OutputEmitterRef<string> = output();
  public readonly passwordLabelKey: InputSignal<string> = input('signup.passwordLabel');
  public readonly confirmPasswordLabelKey: InputSignal<string> = input('signup.confirmPasswordLabel');
  public readonly registerButtonKey: InputSignal<string> = input('signup.registerButton');
  private readonly _translateService = inject(TranslateService);

  errorMessage = signal('');
  hidePassword = signal(true);
  hidePasswordConfirmation = signal(true);

  lengthValid = signal(false);
  hasNumber = signal(false);
  hasUppercase = signal(false);
  passwordTouched = signal(false);

  confirmPasswordFocused = signal(false);



  public readonly passwordForm: ModelSignal<FormGroup> = model.required();
  private subscription?: Subscription;

  get passwordControl() {
    return this.passwordForm().get('password');
  }

  get passwordConfirmControl() {
    return this.passwordForm().get('passwordConfirm');
  }


  get hasPasswordMismatch(): boolean {
    const password = this.passwordControl?.value;
    const confirm = this.passwordConfirmControl?.value;

    return !!(
      password &&
      confirm &&
      password !== confirm
    );
  }

  private passwordMatchValidator(group: FormGroup): null {
    const password = group.get('password')?.value;
    const confirm = group.get('passwordConfirm')?.value;

    if (
      password &&
      confirm &&
      password !== confirm
    ) {
      group.get('passwordConfirm')?.setErrors({
        passwordMismatch: true
      });
    }

    return null;
  }

  public ngOnInit(): void {
    if (!this.passwordForm().contains("password")) {
      this.passwordForm.set(new FormGroup(
        {
          password: new FormControl('', [
            Validators.required,
            Validators.minLength(6),
            Validators.maxLength(12),
          ]),
          passwordConfirm: new FormControl('', [
            Validators.required,
            Validators.minLength(6),
            Validators.maxLength(12),
          ])
        },
        {
          validators: () => this.passwordMatchValidator(this.passwordForm())
        }
      ));    }

    this.subscription = merge(
      this.passwordForm().statusChanges,
      this.passwordForm().valueChanges
    ).subscribe(() => this.updateErrorMessage());
  }

  public ngOnDestroy(): void {
    if (this.subscription) {
      this.subscription.unsubscribe();
    }
  }

  togglePasswordVisibility(event: MouseEvent): void {
    this.hidePassword.set(!this.hidePassword());
    event.stopPropagation();
  }

  togglePasswordConfirmVisibility(event: MouseEvent): void {
    this.hidePasswordConfirmation.set(!this.hidePasswordConfirmation());
    event.stopPropagation();
  }

  private updateRequirements(value: string): void {
    this.lengthValid.set(value.length >= 6 && value.length <= 12);
    this.hasNumber.set(/[0-9]/.test(value));
    this.hasUppercase.set(/[A-Z]/.test(value));
  }

  updateErrorMessage(): void {
    const password = this.passwordControl;
    const passwordConfirm = this.passwordConfirmControl;

    this.updateRequirements(password?.value ?? '');

    if (!password || !passwordConfirm) {
      this.errorMessage.set('');
      return;
    }

    if (
      password.hasError('required') ||
      passwordConfirm.hasError('required')
    ) {
      this.errorMessage.set(
        this._translateService.instant(
          'formPassword.errors.confirmPassword'
        )
      );
      return;
    }

    if (
      password.hasError('minlength') ||
      passwordConfirm.hasError('minlength')
    ) {
      this.errorMessage.set(
        this._translateService.instant(
          'formPassword.errors.minLength'
        )
      );
      return;
    }

    if (
      password.hasError('maxlength') ||
      passwordConfirm.hasError('maxlength')
    ) {
      this.errorMessage.set(
        this._translateService.instant(
          'formPassword.errors.maxLength'
        )
      );
      return;
    }

    this.errorMessage.set('');
  }

  isFormValid(): boolean {
    return this.passwordForm().valid &&
           this.passwordControl?.value === this.passwordConfirmControl?.value &&
           this.passwordControl?.value !== '' &&
           this.lengthValid() &&
           this.hasNumber() &&
           this.hasUppercase();
  }

  onSubmitForm(): void {
    if (this.isFormValid()) {
      this.onSubmit.emit(this.passwordControl?.value || '');
    }
  }
}
