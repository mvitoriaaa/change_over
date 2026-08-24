import {AbstractControl, ValidationErrors, ValidatorFn} from '@angular/forms';

/** Validates that the email belongs to the @foxconn.com domain. */
export function foxconnEmailValidator(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value: string = (control.value || '').trim().toLowerCase();
    if (!value) return null;
    return value.endsWith('@foxconn.com') ? null : {foxconnDomain: true};
  };
}
