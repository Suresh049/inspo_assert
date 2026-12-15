import { AbstractControl, FormControl, FormGroup } from '@angular/forms';

/**
 * Shared form utilities used across components to avoid duplicating
 * form validation display logic (invalid + touched/dirty).
 */

/**
 * Returns true if the given form control exists, is invalid, and has been
 * touched or dirty — used to show validation messages only after user interaction.
 * Same behavior as previous per-component formValidAndTouched methods.
 */
export function formValidAndTouched(
  form: FormGroup | null | undefined,
  controlName: string
): boolean {
  const c = form?.get(controlName);
  return !!(c && c.invalid && (c.dirty || c.touched));
}

/**
 * Marks all top-level controls of the form as touched (for validation display).
 * Matches previous per-component markAllTouched behavior.
 */
export function markAllTouched(form: FormGroup | null | undefined): void {
  if (!form) return;
  Object.keys(form.controls).forEach((key) => {
    const c = form.get(key);
    if (c instanceof FormControl) {
      c.markAsTouched({ onlySelf: true });
    }
  });
}
