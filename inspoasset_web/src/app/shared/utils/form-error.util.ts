import { AbstractControl } from '@angular/forms';
import { VALIDATION } from '../validators/validation.config';

/**
 * Returns a single error message for a form control. Use with AppValidators error keys.
 * Only returns a message when control has errors and is dirty or touched.
 * For pattern errors, use AppValidators.pattern(regex, VALIDATION.PATTERN_KEYS.LABEL) so the error object
 * stores the pattern key and we can return a pattern-specific message here.
 */
export function getFormError(
  control: AbstractControl | null,
  fieldName?: string,
  showWhenSubmitted = false
): string {
  if (!control || !control.errors) {
    return '';
  }
  if (!(control.dirty || control.touched || showWhenSubmitted)) {
    return '';
  }

  const label = fieldName && fieldName.trim() !== '' ? fieldName : 'This field';

  if (control.errors['required']) {
    return `${label} is required.`;
  }

  if (control.errors['email']) {
    return 'Enter a valid email.';
  }

  if (control.errors['noLeadingTrailingSpaces']) {
    return `${label} must not have leading or trailing spaces.`;
  }

  if (control.errors['minlength'] || control.errors['minLength']) {
    const min = control.errors['minlength']?.requiredLength ?? control.errors['minLength']?.requiredLength;
    return `${label} must be at least ${min} characters.`;
  }

  if (control.errors['maxlength'] || control.errors['maxLength']) {
    const max = control.errors['maxlength']?.requiredLength ?? control.errors['maxLength']?.requiredLength;
    return `${label} cannot exceed ${max} characters.`;
  }

  if (control.errors['pattern']) {
    const patternKey = control.errors['pattern'];
    if (patternKey === VALIDATION.PATTERN_KEYS.LABEL) {
      return `${label} may only contain letters, digits, spaces, hyphens, underscores, and parentheses.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE) {
      return `${label} may only contain letters, digits, and spaces.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN) {
      return `${label} may only contain letters, digits, spaces, and hyphens.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.ALPHA_SPACE) {
      return `${label} may only contain letters and spaces.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.SERIAL) {
      return `${label} may only contain letters, digits, hyphens, and underscores.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.PHONE) {
      return `${label} may only contain digits, +, -, parentheses, and spaces.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.EMAIL) {
      return 'Enter a valid email.';
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.COST) {
      return `${label} must be a positive number with at most 2 decimal places.`;
    }
    if (patternKey === VALIDATION.PATTERN_KEYS.TWO_DECIMALS) {
      return `${label} must have at most 2 decimal places.`;
    }
    return `${label} format is invalid.`;
  }

  if (control.errors['positiveNumber']) {
    return `${label} must be greater than zero.`;
  }

  if (control.errors['partPriceInvalidChars']) {
    return `${label} may only contain digits and one decimal point. Letters and special characters are not allowed.`;
  }

  if (control.errors['partPriceMultipleDecimals']) {
    return `${label} must not contain multiple decimal points.`;
  }

  if (control.errors['partQuantityInvalidChars']) {
    return `${label} may only contain digits. Letters, special characters, and decimals are not allowed.`;
  }

  if (control.errors['dateFormatDdMmYyyy']) {
    return 'Enter DD-MM-YYYY.';
  }

  if (control.errors['pastOrTodayDate']) {
    return `${label} cannot be a future date.`;
  }
  if (control.errors['todayOrFutureDate']) {
    return `${label} must not be in the past.`;
  }

  if (control.errors['endBeforeStart']) {
    return 'End date must be on or after the start date.';
  }
  if (control.errors['endNotAfterStart']) {
    return 'End date must be after the start date.';
  }

  if (control.errors['descriptionMinLength']) {
    return 'Please provide a detailed description (min 10 characters).';
  }

  if (control.errors['positiveInteger']) {
    return `${label} must be a positive whole number.`;
  }

  if (control.errors['nonNegativeNumber']) {
    return `${label} cannot be negative.`;
  }

  if (control.errors['whitespace']) {
    return `${label} cannot be only spaces.`;
  }
  if (control.errors['invalidCharacters']) {
    return `${label} may only contain letters, numbers, spaces, hyphens, and underscores.`;
  }
  if (control.errors['invalidName']) {
    return `${label} is invalid.`;
  }
  if (control.errors['invalidStatus']) {
    return `${label} must be a valid value.`;
  }
  if (control.errors['unknownForm']) {
    return `${label} was not found.`;
  }
  if (control.errors['inactiveForm']) {
    return `Only active inspection forms can be selected.`;
  }
  if (control.errors['unknownSite']) {
    return `${label} was not found.`;
  }
  if (control.errors['inactiveSite']) {
    return `Only active sites can be selected.`;
  }
  if (control.errors['inactiveVendor']) {
    return `Only active vendors can be selected.`;
  }
  if (control.errors['unknownVendor']) {
    return `${label} was not found.`;
  }
  if (control.errors['invalidFrequency']) {
    return `Choose Daily, Weekly, or Monthly.`;
  }
  if (control.errors['unknownAsset']) {
    return `${label} was not found.`;
  }
  if (control.errors['inactiveAsset']) {
    return `Only active assets can be selected.`;
  }
  if (control.errors['assetSiteMismatch']) {
    return `Each selected asset must belong to the chosen site.`;
  }
  if (control.errors['unknownUser']) {
    return `${label} was not found.`;
  }
  if (control.errors['inactiveUser']) {
    return `Only active users can be selected.`;
  }
  if (control.errors['unknownAudit']) {
    return `${label} was not found.`;
  }
  if (control.errors['inactiveAudit']) {
    return `Only active audit campaigns can be selected.`;
  }
  if (control.errors['invalidDate']) {
    return `${label} must be a valid date.`;
  }
  if (control.errors['pastDate']) {
    return `${label} must be today or in the future.`;
  }

  return '';
}
