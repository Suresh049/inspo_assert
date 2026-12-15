import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { VALIDATION } from './validation.config';

/**
 * Reusable validator functions. Compose per page (e.g. Asset: required, minLength(2), maxLength(200), pattern; Material: required, minLength(3), maxLength(50), pattern).
 */
export class AppValidators {
  /** Required: null/undefined/empty or whitespace-only is invalid. */
  static required(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value.toString().trim() === '') {
        return { required: true };
      }
      return null;
    };
  }

  /** Min length (uses string length; pass trimmed value or combine with noLeadingTrailingSpaces). */
  static minLength(min: number): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (!control.value) return null;
      const value = control.value.toString();
      if (value.length < min) {
        return {
          minLength: {
            requiredLength: min,
            actualLength: value.length
          }
        };
      }
      return null;
    };
  }

  /** Max length. */
  static maxLength(max: number): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (!control.value) return null;
      const value = control.value.toString();
      if (value.length > max) {
        return {
          maxLength: {
            requiredLength: max,
            actualLength: value.length
          }
        };
      }
      return null;
    };
  }

  /** Optional field; when provided, trimmed value must meet minimum length. */
  static optionalTrimmedMinLength(min: number, errorKey: string = 'minLength'): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null) return null;
      const rawValue = control.value.toString();
      if (rawValue === '') return null;
      const trimmedValue = rawValue.trim();
      if (trimmedValue.length < min) {
        return {
          [errorKey]: {
            requiredLength: min,
            actualLength: trimmedValue.length
          }
        };
      }
      return null;
    };
  }

  /** Pattern validation (pattern passed from page). Optional patternKey stored in errors for pattern-specific messages in getFormError. */
  static pattern(pattern: RegExp, patternKey?: string): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (!control.value) return null;
      const value = control.value.toString();
      if (!pattern.test(value)) {
        return { pattern: patternKey ?? true };
      }
      return null;
    };
  }

  /** No leading or trailing spaces (reject "  foo  " or "  "). */
  static noLeadingTrailingSpaces(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value.toString().trim() === '') return null;
      const value = control.value.toString();
      if (value !== value.trim()) {
        return { noLeadingTrailingSpaces: true };
      }
      return null;
    };
  }

  /** Numeric value must be > 0 (e.g. Purchased Cost). Rejects empty, zero, negative, non-numeric. */
  static positiveNumber(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const num = parseFloat(String(control.value).trim());
      if (isNaN(num) || num <= 0) {
        return { positiveNumber: true };
      }
      return null;
    };
  }

  /** Cost: required, > 0, max 2 decimal places. Use with required() for cost field. */
  static cost(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const s = String(control.value).trim();
      const num = parseFloat(s);
      if (isNaN(num) || num <= 0) return { positiveNumber: true };
      if (!/^\d+(\.\d{1,2})?$/.test(s)) return { pattern: 'PATTERN_COST' };
      return null;
    };
  }

  /**
   * Parts – Part price: digits and at most one decimal point; value must be > 0.
   * Rejects letters, special chars, zero, negatives, multiple decimal points, >2 decimal places.
   */
  static partPrice(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const s = String(control.value).trim();
      if ((s.match(/\./g) || []).length > 1) {
        return { partPriceMultipleDecimals: true };
      }
      if (/[a-zA-Z]/.test(s) || /[^0-9.]/.test(s)) {
        return { partPriceInvalidChars: true };
      }
      if (/^-/.test(s) || /^\+/.test(s)) {
        return { positiveNumber: true };
      }
      if (!/^\d+(\.\d+)?$/.test(s)) {
        return { partPriceInvalidChars: true };
      }
      const num = parseFloat(s);
      if (isNaN(num) || num <= 0) {
        return { positiveNumber: true };
      }
      if (!/^\d+(\.\d{1,2})?$/.test(s)) {
        return { pattern: VALIDATION.PATTERN_KEYS.COST };
      }
      return null;
    };
  }

  /**
   * Parts – Part quantity: positive integers only (> 0).
   * Rejects letters, special chars, zero, negatives, decimals.
   */
  static partQuantity(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const s = String(control.value).trim();
      if (/[a-zA-Z]/.test(s) || /[^0-9]/.test(s) || /\./.test(s)) {
        return { partQuantityInvalidChars: true };
      }
      if (/^-/.test(s) || /^\+/.test(s) || s === '0' || /^0\d*$/.test(s)) {
        return { positiveNumber: true };
      }
      if (!/^[1-9]\d*$/.test(s)) {
        return { positiveInteger: true };
      }
      return null;
    };
  }

  /** Validity field must be DD-MM-YYYY, ISO date (API), or a valid Date. Rejects 'abc', wrong separators, invalid dates. */
  static dateFormatDdMmYyyy(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const v = control.value;
      if (v instanceof Date && !isNaN(v.getTime())) return null;
      if (typeof v === 'string') {
        const s = v.trim();
        if (/^\d{2}-\d{2}-\d{4}$/.test(s)) {
          const [dd, mm, yyyy] = s.split('-').map(Number);
          const date = new Date(yyyy, mm - 1, dd);
          if (isNaN(date.getTime()) || date.getDate() !== dd || date.getMonth() !== mm - 1 || date.getFullYear() !== yyyy) {
            return { dateFormatDdMmYyyy: true };
          }
          return null;
        }
        if (/^\d{4}-\d{2}-\d{2}/.test(s)) {
          const d = new Date(s.split('T')[0]);
          return isNaN(d.getTime()) ? { dateFormatDdMmYyyy: true } : null;
        }
        return { dateFormatDdMmYyyy: true };
      }
      return { dateFormatDdMmYyyy: true };
    };
  }

  /** Date must be today or in the past (no future dates). Accepts Date, DD-MM-YYYY string, or ISO date string. */
  static pastOrTodayDate(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const d = control.value;
      let date: Date;
      if (d instanceof Date) {
        date = d;
      } else if (typeof d === 'string' && /^\d{2}-\d{2}-\d{4}$/.test(d)) {
        const [dd, mm, yyyy] = d.split('-');
        date = new Date(parseInt(yyyy, 10), parseInt(mm, 10) - 1, parseInt(dd, 10));
      } else if (typeof d === 'string' && d.includes('T')) {
        date = new Date(d.split('T')[0]);
      } else {
        date = new Date(d);
      }
      if (isNaN(date.getTime())) return { pastOrTodayDate: true };
      const today = new Date();
      today.setHours(23, 59, 59, 999);
      if (date > today) return { pastOrTodayDate: true };
      return null;
    };
  }

  /** Date must be today or in the future (no past dates). Accepts Date, DD-MM-YYYY string, or ISO date string. */
  static todayOrFutureDate(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const d = control.value;
      let date: Date;
      if (d instanceof Date) {
        date = d;
      } else if (typeof d === 'string' && /^\d{2}-\d{2}-\d{4}$/.test(d)) {
        const [dd, mm, yyyy] = d.split('-');
        date = new Date(parseInt(yyyy, 10), parseInt(mm, 10) - 1, parseInt(dd, 10));
      } else if (typeof d === 'string' && d.includes('T')) {
        date = new Date(d.split('T')[0]);
      } else {
        date = new Date(d);
      }
      if (isNaN(date.getTime())) return { todayOrFutureDate: true };
      const inputDate = new Date(date.getFullYear(), date.getMonth(), date.getDate());
      const today = new Date();
      const todayOnly = new Date(today.getFullYear(), today.getMonth(), today.getDate());
      if (inputDate < todayOnly) return { todayOrFutureDate: true };
      return null;
    };
  }

  /** When value is present, must be a positive integer (e.g. Asset Life in months). Optional field. */
  static positiveIntegerOptional(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const s = String(control.value).trim();
      const num = parseInt(s, 10);
      if (isNaN(num) || num < 1 || !/^\d+$/.test(s)) {
        return { positiveInteger: true };
      }
      return null;
    };
  }

  /** Non-negative number (e.g. Salvage Value >= 0). */
  static nonNegativeNumber(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      if (control.value == null || control.value === '') return null;
      const num = parseFloat(String(control.value).trim());
      if (isNaN(num) || num < 0) return { nonNegativeNumber: true };
      return null;
    };
  }

  /**
   * End date control must be strictly after the sibling start date (same calendar day is invalid).
   * Use on endDate with startDate already validated. Parses Date, DD-MM-YYYY, or ISO date strings.
   */
  static endAfterStart(startField: string): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const parent = control.parent;
      if (!parent) return null;
      const startRaw = parent.get(startField)?.value;
      const endRaw = control.value;
      if (startRaw == null || startRaw === '' || endRaw == null || endRaw === '') {
        return null;
      }
      const startDate = AppValidators.toDateOnlyValue(startRaw);
      const endDate = AppValidators.toDateOnlyValue(endRaw);
      if (!startDate || !endDate) return null;
      const s = new Date(startDate.getFullYear(), startDate.getMonth(), startDate.getDate()).getTime();
      const e = new Date(endDate.getFullYear(), endDate.getMonth(), endDate.getDate()).getTime();
      if (e <= s) {
        return { endNotAfterStart: true };
      }
      return null;
    };
  }

  /**
   * End date control must be on or after the sibling start date (same calendar day allowed).
   * Use on endDate with startDate already validated. Parses Date, DD-MM-YYYY, or ISO date strings.
   */
  static endAfterOrEqualStart(startField: string): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const parent = control.parent;
      if (!parent) return null;
      const startRaw = parent.get(startField)?.value;
      const endRaw = control.value;
      if (startRaw == null || startRaw === '' || endRaw == null || endRaw === '') {
        return null;
      }
      const startDate = AppValidators.toDateOnlyValue(startRaw);
      const endDate = AppValidators.toDateOnlyValue(endRaw);
      if (!startDate || !endDate) return null;
      const s = new Date(startDate.getFullYear(), startDate.getMonth(), startDate.getDate()).getTime();
      const e = new Date(endDate.getFullYear(), endDate.getMonth(), endDate.getDate()).getTime();
      if (e < s) {
        return { endBeforeStart: true };
      }
      return null;
    };
  }

  private static toDateOnlyValue(value: unknown): Date | null {
    if (value == null || value === '') return null;
    if (value instanceof Date) {
      return isNaN(value.getTime()) ? null : value;
    }
    if (typeof value === 'string' && /^\d{2}-\d{2}-\d{4}$/.test(value)) {
      const [dd, mm, yyyy] = value.split('-').map(Number);
      const date = new Date(yyyy, mm - 1, dd);
      if (
        isNaN(date.getTime()) ||
        date.getDate() !== dd ||
        date.getMonth() !== mm - 1 ||
        date.getFullYear() !== yyyy
      ) {
        return null;
      }
      return date;
    }
    if (typeof value === 'string' && value.includes('T')) {
      const d = new Date(value.split('T')[0]);
      return isNaN(d.getTime()) ? null : d;
    }
    const d = new Date(value as string);
    return isNaN(d.getTime()) ? null : d;
  }
}
