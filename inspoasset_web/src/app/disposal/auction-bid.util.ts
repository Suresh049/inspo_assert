import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export interface LotBidInfo {
  startingBid?: number | string | null;
  currentBid?: number | string | null;
}

export function hasCurrentBid(currentBid: unknown): boolean {
  if (currentBid == null || currentBid === '') {
    return false;
  }

  const parsed = parseFloat(String(currentBid));
  return !isNaN(parsed) && parsed > 0;
}

export function getMinimumBidAmount(lot: LotBidInfo | null | undefined): number | null {
  if (!lot) {
    return null;
  }

  const startingBid = parseFloat(String(lot.startingBid ?? ''));
  if (isNaN(startingBid)) {
    return null;
  }

  if (hasCurrentBid(lot.currentBid)) {
    const currentBid = parseFloat(String(lot.currentBid));
    return currentBid + 1;
  }

  return startingBid;
}

export function getMinimumBidValidationMessage(minimumBid: number): string {
  return `Minimum bid amount is ₹${minimumBid.toFixed(2)}.`;
}

export function isBidAmountValid(bidAmount: unknown, lot: LotBidInfo | null | undefined): boolean {
  const minimumBid = getMinimumBidAmount(lot);
  if (minimumBid == null) {
    return false;
  }

  const amount = parseFloat(String(bidAmount ?? ''));
  if (isNaN(amount)) {
    return false;
  }

  return amount >= minimumBid;
}

export function minimumBidValidator(getLot: () => LotBidInfo | null | undefined): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const lot = getLot();
    const minimumBid = getMinimumBidAmount(lot);
    if (minimumBid == null) {
      return null;
    }

    const value = control.value;
    if (value == null || value === '') {
      return null;
    }

    const amount = parseFloat(String(value));
    if (isNaN(amount)) {
      return null;
    }

    return amount >= minimumBid ? null : { minimumBid: { minimumBid } };
  };
}
