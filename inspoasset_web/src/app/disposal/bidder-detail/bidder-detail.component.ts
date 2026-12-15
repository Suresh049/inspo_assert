import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AppValidators } from 'src/app/shared/validators/app.validators';
import {
  getMinimumBidAmount,
  getMinimumBidValidationMessage,
  isBidAmountValid,
  minimumBidValidator
} from '../auction-bid.util';

@Component({
  selector: 'app-bidder-detail',
  templateUrl: './bidder-detail.component.html',
  styleUrls: ['./bidder-detail.component.scss']
})
export class BidderDetailComponent implements OnInit {
  @ViewChild('complianceModal') complianceModalTemplate!: TemplateRef<any>;
  @ViewChild('bidModal') bidModalTemplate!: TemplateRef<any>;
  
  bidderIdValue: any;
  bidderData: any;
  complianceList: any = [];
  myBids: any = [];
  availableAuctions: any = [];
  auctionLots: any = {}; // Map of auctionId -> lots[]
  availableAssets: any = [];
  selectedLotForBid: any = null;
  activeUsers: any[] = [];

  public complianceForm: FormGroup | any;
  public bidForm: FormGroup | any;
  private modalRef: any;

  checkTypes = [
    { value: 'BACKGROUND_CHECK', label: 'Background Check' },
    { value: 'TAX_CLEARANCE', label: 'Tax Clearance' },
    { value: 'LICENSE_VERIFICATION', label: 'License Verification' }
  ];

  complianceStatuses = [
    { value: 'PASSED', label: 'Passed' },
    { value: 'FAILED', label: 'Failed' },
    { value: 'PENDING', label: 'Pending' }
  ];

  private readonly notifier: NotifierService;

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    private notifierService: NotifierService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private datePipe: DatePipe,
    private modalService: NgbModal
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.bidderIdValue = params["bidderId"];
      lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.queryById(this.bidderIdValue);
    this.queryCompliance();
    this.queryMyBids();
    this.queryAvailableAuctions();
    this.queryAssets();
    this.loadActiveUsers();
    this.initForms();
  }

  loadActiveUsers(): void {
    this.auth.queryService('users/active', {}).then((data: any) => {
      this.activeUsers = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => {
      this.activeUsers = [];
    });
  }

  getUserDisplayName(user: any): string {
    if (!user) return '';
    const fullName = [user.firstName, user.lastName].filter(Boolean).join(' ').trim();
    return fullName || user.name || user.userName || user.username || user.email || user.userId || user.id || '';
  }

  get maxCheckDate(): string {
    return new Date().toISOString().split('T')[0];
  }

  get minExpiryDate(): string {
    const checkDate = this.complianceForm?.get('checkDate')?.value;
    if (!checkDate) {
      return '';
    }
    const date = new Date(`${checkDate}T00:00:00`);
    date.setDate(date.getDate() + 1);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  initForms(): void {
    this.complianceForm = this.fb.group({
      complianceId: [null],
      checkType: ['', [Validators.required]],
      checkDate: [new Date().toISOString().split('T')[0], [Validators.required, AppValidators.pastOrTodayDate()]],
      status: ['PENDING', [Validators.required]],
      expiryDate: ['', [AppValidators.endAfterStart('checkDate')]],
      verifiedBy: [''],
      notes: ['']
    });

    this.bidForm = this.fb.group({
      bidAmount: ['', [Validators.required]],
      notes: ['']
    });

    this.complianceForm.get('checkDate')?.valueChanges.subscribe(() => {
      this.complianceForm.get('expiryDate')?.updateValueAndValidity({ emitEvent: false });
    });
  }

  queryById(bidderId: string): void {
    this.auth.queryService("bidder/" + bidderId, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.bidderData = data.data;
      } else {
        this.notifier.notify('error', 'Bidder not found');
        this.goBack();
      }
    }).catch((err) => {
      console.error('Error fetching bidder:', err);
      this.notifier.notify('error', 'Error loading bidder');
    });
  }

  queryCompliance(): void {
    if (!this.bidderIdValue) return;
    
    this.auth.queryService(`bidder/${this.bidderIdValue}/compliance`, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.complianceList = data.data;
      } else {
        this.complianceList = [];
      }
    }).catch((err) => {
      console.error('Error fetching compliance:', err);
      this.complianceList = [];
    });
  }

  openComplianceModal(): void {
    this.complianceForm.reset();
    this.complianceForm.patchValue({
      status: 'PENDING',
      checkDate: new Date().toISOString().split('T')[0]
    });
    this.modalRef = this.modalService.open(this.complianceModalTemplate, {
      size: 'lg',
      backdrop: 'static',
      keyboard: false
    });
  }

  editCompliance(compliance: any): void {
    if (!compliance?.complianceId) {
      this.notifier.notify('error', 'Invalid compliance data');
      return;
    }

    this.complianceForm.reset();
    this.modalRef = this.modalService.open(this.complianceModalTemplate, {
      size: 'lg',
      backdrop: 'static',
      keyboard: false
    });

    setTimeout(() => {
      this.complianceForm.patchValue({
        complianceId: compliance.complianceId,
        checkType: compliance.checkType || '',
        checkDate: this.formatDateForInput(compliance.checkDate),
        status: compliance.status || 'PENDING',
        expiryDate: this.formatDateForInput(compliance.expiryDate),
        verifiedBy: compliance.verifiedBy || '',
        notes: compliance.notes || ''
      });
    }, 100);
  }

  formatDateForInput(date: any): string {
    if (!date) return '';
    const formatted = this.datePipe.transform(date, 'yyyy-MM-dd');
    if (formatted) return formatted;
    if (typeof date === 'string' && date.length >= 10) return date.substring(0, 10);
    return '';
  }

  closeComplianceModal(): void {
    if (this.modalRef) {
      this.modalRef.close();
      this.modalRef = null;
    }
    this.complianceForm.reset();
  }

  submitCompliance(): void {
    if (this.complianceForm.invalid) {
      this.complianceForm.markAllAsTouched();
      return;
    }

    const value = this.complianceForm.value;
    const complianceId = value.complianceId;

    if (complianceId) {
      this.auth.updateService(`bidder/${this.bidderIdValue}/compliance/${complianceId}`, value).then((data: any) => {
        if (data && data.code === '0000') {
          this.notifier.notify('success', 'Compliance check updated successfully');
          this.closeComplianceModal();
          this.queryCompliance();
          this.queryById(this.bidderIdValue);
        } else {
          this.notifier.notify('error', data?.message || 'Failed to update compliance check');
        }
      }).catch((err) => {
        console.error('Error updating compliance check:', err);
        this.notifier.notify('error', 'Error updating compliance check');
      });
    } else {
      this.auth.createService(`bidder/${this.bidderIdValue}/compliance`, value).then((data: any) => {
        if (data && data.code === '0000') {
          this.notifier.notify('success', 'Compliance check added successfully');
          this.closeComplianceModal();
          this.queryCompliance();
          this.queryById(this.bidderIdValue);
        } else {
          this.notifier.notify('error', data?.message || 'Failed to add compliance check');
        }
      }).catch((err) => {
        console.error('Error adding compliance check:', err);
        this.notifier.notify('error', 'Error adding compliance check');
      });
    }
  }

  checkEligibility(): void {
    this.auth.createService(`bidder/${this.bidderIdValue}/checkEligibility`, {}).then((data: any) => {
      if (data && data.code === '0000') {
        const eligible = data.data;
        if (eligible) {
          this.notifier.notify('success', data?.message || 'Bidder is eligible to bid');
        } else {
          this.notifier.notify('warning', data?.message || 'Bidder is not eligible to bid');
        }
      }
    }).catch((err) => {
      console.error('Error checking eligibility:', err);
      this.notifier.notify('error', 'Error checking eligibility');
    });
  }

  goBack(): void {
    const lang = this.route.snapshot.params['language'] || 'en';
    this.router.navigate([`/${lang}/home/bidder`]);
  }

  // ========== My Bids Section ==========
  queryMyBids(): void {
    if (!this.bidderIdValue) return;
    
    this.auth.queryService(`bidder/${this.bidderIdValue}/bids`, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.myBids = Array.isArray(data.data) ? data.data : [];
        // Sort by bid time descending (most recent first)
        this.myBids.sort((a: any, b: any) => {
          const timeA = new Date(a.bidTime).getTime();
          const timeB = new Date(b.bidTime).getTime();
          return timeB - timeA;
        });
      } else {
        this.myBids = [];
      }
    }).catch((err) => {
      console.error('Error fetching bids:', err);
      this.myBids = [];
    });
  }

  // ========== Available Auctions Section ==========
  queryAvailableAuctions(): void {
    this.auth.queryService("auction", {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        const allAuctions = Array.isArray(data.data) ? data.data : [];
        this.availableAuctions = allAuctions.filter(
          (a: any) => a.status === 'SCHEDULED' || a.status === 'IN_PROGRESS'
        );
        // Load lots for each auction
        this.availableAuctions.forEach((auction: any) => {
          const auctionId = this.getAuctionId(auction);
          if (auctionId) {
            this.queryLotsForAuction(auctionId);
          }
        });
      } else {
        this.availableAuctions = [];
      }
    }).catch((err) => {
      console.error('Error fetching auctions:', err);
      this.availableAuctions = [];
    });
  }

  queryLotsForAuction(auctionId: string): void {
    this.auth.queryService(`auction/${auctionId}/lots`, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        const lots = Array.isArray(data.data) ? data.data : [];
        // Filter only ACTIVE lots and add auctionId to each lot
        this.auctionLots[auctionId] = lots
          .filter((lot: any) => lot.status === 'ACTIVE')
          .map((lot: any) => ({ ...lot, auctionId: auctionId }));
        this.refreshSelectedLotForBid();
      } else {
        this.auctionLots[auctionId] = [];
      }
    }).catch((err) => {
      console.error(`Error fetching lots for auction ${auctionId}:`, err);
      this.auctionLots[auctionId] = [];
    });
  }

  queryAssets(): void {
    this.auth.queryService("asset", {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.availableAssets = Array.isArray(data.data) ? data.data : [];
      } else if (Array.isArray(data)) {
        this.availableAssets = data;
      } else {
        this.availableAssets = [];
      }
    }).catch((err) => {
      console.error('Error fetching assets:', err);
      this.availableAssets = [];
    });
  }

  getAuctionId(auction: any): string | null {
    return auction?.auctionId ?? auction?.id ?? null;
  }

  getLotsForAuction(auctionId: string | null | undefined): any[] {
    if (!auctionId) {
      return [];
    }
    return this.auctionLots[auctionId] || [];
  }

  getAssetName(assetId: string): string {
    const asset = this.availableAssets.find((a: any) => a.assetId === assetId);
    return asset ? asset.assetName : assetId;
  }

  // ========== Place Bid Functionality ==========
  canPlaceBid(): boolean {
    return this.bidderData?.status === 'ACTIVE' && 
           this.bidderData?.complianceStatus === 'COMPLIANT';
  }

  openBidModal(lot: any, auctionId?: string | null): void {
    try {
      if (!this.canPlaceBid()) {
        this.notifier.notify('warning', 'You are not eligible to place bids. Please check your status and compliance.');
        return;
      }

      if (!lot?.lotId) {
        this.notifier.notify('error', 'Invalid lot data');
        return;
      }

      const resolvedAuctionId = auctionId ?? lot?.auctionId;
      if (!resolvedAuctionId) {
        this.notifier.notify('error', "Cannot read properties of null (reading 'auctionId')");
        return;
      }

      this.selectedLotForBid = { ...lot, auctionId: resolvedAuctionId };
      this.bidForm.reset();
      this.setupBidAmountValidators();
      this.bidForm.patchValue({
        bidAmount: getMinimumBidAmount(this.selectedLotForBid)
      });
      this.modalRef = this.modalService.open(this.bidModalTemplate, {
        size: 'md',
        backdrop: 'static',
        keyboard: false
      });
    } catch (error: any) {
      console.error('Error opening bid modal:', error);
      this.notifier.notify('error', error?.message || "Cannot read properties of null (reading 'auctionId')");
    }
  }

  setupBidAmountValidators(): void {
    const bidAmountControl = this.bidForm.get('bidAmount');
    bidAmountControl?.setValidators([
      Validators.required,
      minimumBidValidator(() => this.selectedLotForBid)
    ]);
    bidAmountControl?.updateValueAndValidity({ emitEvent: false });
  }

  refreshSelectedLotForBid(): void {
    if (!this.selectedLotForBid?.lotId || !this.selectedLotForBid?.auctionId) {
      return;
    }

    const lots = this.auctionLots[this.selectedLotForBid.auctionId] || [];
    const updatedLot = lots.find((lot: any) => lot.lotId === this.selectedLotForBid.lotId);
    if (!updatedLot) {
      return;
    }

    this.selectedLotForBid = updatedLot;
    this.setupBidAmountValidators();
    this.bidForm.get('bidAmount')?.updateValueAndValidity();
  }

  get minimumBidAmount(): number | null {
    return getMinimumBidAmount(this.selectedLotForBid);
  }

  getBidAmountError(): string {
    const control = this.bidForm?.get('bidAmount');
    if (!control?.invalid || !(control.dirty || control.touched)) {
      return '';
    }

    if (control.errors?.['required']) {
      return 'Bid amount is required';
    }

    if (control.errors?.['minimumBid']) {
      return getMinimumBidValidationMessage(control.errors['minimumBid'].minimumBid);
    }

    return '';
  }

  closeBidModal(): void {
    if (this.modalRef) {
      this.modalRef.close();
      this.modalRef = null;
    }
    this.selectedLotForBid = null;
    this.bidForm.reset();
  }

  submitBid(): void {
    if (this.bidForm.invalid || !this.selectedLotForBid) {
      this.bidForm.markAllAsTouched();
      return;
    }

    if (!this.canPlaceBid()) {
      this.notifier.notify('error', 'You are not eligible to place bids');
      return;
    }

    const bidData = {
      lotId: this.selectedLotForBid.lotId,
      bidderId: this.bidderIdValue, // Auto-filled from URL
      bidAmount: parseFloat(this.bidForm.value.bidAmount),
      notes: this.bidForm.value.notes || ''
    };

    if (!isBidAmountValid(bidData.bidAmount, this.selectedLotForBid)) {
      const minimumBid = getMinimumBidAmount(this.selectedLotForBid);
      this.notifier.notify(
        'error',
        minimumBid != null
          ? getMinimumBidValidationMessage(minimumBid)
          : 'Bid amount is invalid'
      );
      return;
    }

    const auctionId = this.selectedLotForBid.auctionId;

    this.auth.createService(`auction/lot/${this.selectedLotForBid.lotId}/bid`, bidData).then((data: any) => {
      if (data && data.code === '0000') {
        this.notifier.notify('success', 'Bid placed successfully');
        this.closeBidModal();
        this.queryMyBids();
        if (auctionId) {
          this.queryLotsForAuction(auctionId);
        }
      } else {
        this.notifier.notify('error', data?.message || 'Failed to place bid');
      }
    }).catch((err) => {
      console.error('Error placing bid:', err);
      this.notifier.notify('error', err?.message || 'Error placing bid');
    });
  }

  viewAuctionDetails(auctionId: string | null): void {
    if (!auctionId) {
      this.notifier.notify('error', "Cannot read properties of null (reading 'auctionId')");
      return;
    }
    const lang = this.route.snapshot.params['language'] || 'en';
    this.router.navigate([`/${lang}/home/auction/${auctionId}`]);
  }

  getBidderStatusClass(status: string): string {
    if (status === 'ACTIVE') return 'bidder-detail-badge-success';
    if (status === 'SUSPENDED') return 'bidder-detail-badge-warning';
    if (status === 'BLACKLISTED') return 'bidder-detail-badge-danger';
    return '';
  }

  getComplianceClass(c: string): string {
    if (c === 'COMPLIANT') return 'bidder-detail-badge-success';
    if (c === 'NON_COMPLIANT') return 'bidder-detail-badge-danger';
    if (c === 'PENDING') return 'bidder-detail-badge-warning';
    return '';
  }

  getComplianceCheckClass(status: string): string {
    if (status === 'PASSED') return 'bidder-detail-badge-success';
    if (status === 'FAILED') return 'bidder-detail-badge-danger';
    if (status === 'PENDING') return 'bidder-detail-badge-warning';
    return '';
  }

  getBidStatusClass(status: string): string {
    if (status === 'WINNING') return 'bidder-detail-badge-success';
    if (status === 'ACTIVE') return 'bidder-detail-badge-info';
    if (status === 'OUTBID') return 'bidder-detail-badge-secondary';
    if (status === 'WITHDRAWN') return 'bidder-detail-badge-warning';
    return '';
  }

}
