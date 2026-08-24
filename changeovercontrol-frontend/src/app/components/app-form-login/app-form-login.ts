import {Component, model, ModelSignal, OnDestroy, OnInit, output, OutputEmitterRef, signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormControl, FormGroup, ReactiveFormsModule, Validators} from "@angular/forms";
import {merge, Subscription} from 'rxjs';
import {RouterLink} from '@angular/router';

import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {MatIconModule} from '@angular/material/icon';
import {TranslatePipe, TranslateService} from '@ngx-translate/core';


@Component({
  selector: 'app-form-login',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    TranslatePipe,
  ],
  templateUrl: './app-form-login.html',
  styleUrl: './app-form-login.scss'
})
export class FormLogin implements OnInit, OnDestroy {
  public readonly onSubmit: OutputEmitterRef<void> = output();

  errorMessage = signal('');
  hidePassword = signal(true);

  public readonly loginForm: ModelSignal<FormGroup> = model.required();
  private subscription?: Subscription;

  constructor(private translateService: TranslateService) {
  }

  get registrationForm() {
    return this.loginForm().get('registration');
  }

  public ngOnInit(): void {
    if (!this.loginForm().contains("id")) {
      this.loginForm.set(new FormGroup({
        registration: new FormControl('', [
          Validators.minLength(3),
        ]),
        password: new FormControl('')
      }));
    }

    this.subscription = merge(this.loginForm().statusChanges, this.loginForm().valueChanges)
      .subscribe(() => this.updateErrorMessage());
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

  updateErrorMessage(): void {
    if (this.registrationForm?.hasError('minlength')) {
      this.errorMessage.set(this.translateService.instant('validation.minLength', {min: 3}));
    } else {
      this.errorMessage.set('');
    }
  }


  onSubmitForm(message?: any): void {
    this.onSubmit.emit();
  }
}
