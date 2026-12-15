/**
 * Configurable validation rules. Use VALIDATION.* with AppValidators (field-agnostic).
 * Example: AppValidators.minLength(VALIDATION.LEN_2), AppValidators.pattern(VALIDATION.PATTERN_LABEL, VALIDATION.PATTERN_KEYS.LABEL)
 */
export const VALIDATION = {
  LEN_2: 2,
  LEN_3: 3,
  LEN_100: 100,
  LEN_200: 200,
  LEN_500: 500,
  /** Asset image: max 5 MB (validation.md) */
  ASSET_IMAGE_MAX_BYTES: 5 * 1024 * 1024,
  /** Allowed image extensions (lowercase): JPG, JPEG, PNG, WEBP */
  ASSET_IMAGE_EXTENSIONS: ['.jpg', '.jpeg', '.png', '.webp'],
  ASSET_IMAGE_ACCEPT: '.jpg,.jpeg,.png,.webp',
  /** Label/name: letters, digits, space, hyphen, underscore, parentheses (e.g. asset name) */
  PATTERN_LABEL: /^[a-zA-Z0-9 \-_()]+$/,
  /** Site name: letters, digits, space only (alphanumeric + space) */
  PATTERN_ALPHA_NUM_SPACE: /^[a-zA-Z0-9 ]*$/,
  /** Name: letters, digits, spaces, hyphen, underscore */
  PATTERN_ALPHA_NUM_SPACE_HYPHEN: /^[a-zA-Z0-9 _-]+$/,
  /** Person name: letters and internal spaces only. */
  PATTERN_ALPHA_SPACE: /^[a-zA-Z ]+$/,
  /** Serial number: letters, digits, hyphen, underscore only (validation.md) */
  PATTERN_SERIAL: /^[a-zA-Z0-9\-_]+$/,
  /** Phone: digits, +, -, (, ), space only. */
  PATTERN_PHONE: /^[0-9+\-() ]+$/,
  /** Email: requires local@domain.tld (domain must include dot). */
  PATTERN_EMAIL: /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/,
  /** Cost: positive number, max 2 decimal places */
  PATTERN_COST: /^\d+(\.\d{1,2})?$/,
  /** Numeric with max 2 decimal places (e.g. salvage value ≥ 0) */
  PATTERN_TWO_DECIMALS: /^\d+(\.\d{1,2})?$/,
  /** Keys to use with AppValidators.pattern(regex, key) so getFormError can return pattern-specific messages. */
  PATTERN_KEYS: {
    LABEL: 'PATTERN_LABEL',
    ALPHA_NUM_SPACE: 'PATTERN_ALPHA_NUM_SPACE',
    ALPHA_NUM_SPACE_HYPHEN: 'PATTERN_ALPHA_NUM_SPACE_HYPHEN',
    ALPHA_SPACE: 'PATTERN_ALPHA_SPACE',
    SERIAL: 'PATTERN_SERIAL',
    PHONE: 'PATTERN_PHONE',
    EMAIL: 'PATTERN_EMAIL',
    COST: 'PATTERN_COST',
    TWO_DECIMALS: 'PATTERN_TWO_DECIMALS'
  }
} as const;
