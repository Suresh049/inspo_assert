import { Component, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormControl, FormGroup, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import {
  getMinimumBidAmount,
  getMinimumBidValidationMessage,
  isBidAmountValid,
  minimumBidValidator
} from '../auction-bid.util';

@Component({
  selector: 'app-auction-detail',
  templateUrl: './auction-detail.component.html',
  styleUrls: ['./auction-detail.component.scss']
})
export class AuctionDetailComponent implements OnInit {
  @ViewChild('lotModal') lotModalTemplate!: TemplateRef<any>;
  @ViewChild('bidModal') bidModalTemplate!: TemplateRef<any>;
  @ViewChild('bidsModal') bidsModalTemplate!: TemplateRef<any>;
  
  auctionIdValue: any;
  auctionData: any;
  lotsList: any = [];
  availableAssets: any = [];
  availableBidders: any = [];
  selectedLotForBid: any = null;
  bidsForLot: any = [];
  completingAuction = false;

  public lotForm: FormGroup | any;
  public bidForm: FormGroup | any;
  private modalRef: any;

  lotStatuses = [
    { value: 'PENDING', label: 'Pending' },
    { value: 'ACTIVE', label: 'Active' },
    { value: 'SOLD', label: 'Sold' },
    { value: 'UNSOLD', label: 'Unsold' },
    { value: 'WITHDRAWN', label: 'Withdrawn' }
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
      this.auctionIdValue = params["auctionId"];
      lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.queryById(this.auctionIdValue);
    this.queryLots();
    this.queryAssets();
    this.queryBidders();
    this.initForms();
  }

  initForms(): void {
    this.lotForm = this.fb.group({
      lotId: [null],
      lotNumber: ['', [Validators.required]],
      assetId: ['', [Validators.required]],
      startingBid: ['', [Validators.required]],
      reservePrice: ['', [this.reservePriceGreaterThanStartingBidValidator.bind(this)]],
      currentBid: [''],
      status: ['PENDING', [Validators.required]],
      description: [''],
      notes: ['']
    });

    this.bidForm = this.fb.group({
      bidderId: ['', [Validators.required]],
      bidAmount: ['', [Validators.required]],
      notes: ['']
    });

    this.lotForm.get('startingBid')?.valueChanges.subscribe(() => {
      this.lotForm.get('reservePrice')?.updateValueAndValidity({ emitEvent: false });
    });
  }

  private reservePriceGreaterThanStartingBidValidator(control: AbstractControl): ValidationErrors | null {
    const parent = control.parent;
    if (!parent) return null;

    const reservePriceRaw = control.value;
    const startingBidRaw = parent.get('startingBid')?.value;
    if (reservePriceRaw == null || reservePriceRaw === '') return null;

    const reservePrice = parseFloat(reservePriceRaw);
    const startingBid = parseFloat(startingBidRaw);
    if (isNaN(reservePrice) || isNaN(startingBid)) return null;

    return reservePrice > startingBid ? null : { reserveGreaterThanStartingBid: true };
  }

  getLotFieldError(controlName: string, label: string): string {
    const control = this.lotForm.get(controlName);
    if (!control?.invalid || !(control.dirty || control.touched)) return '';

    if (control.errors?.['required']) {
      return `${label} is required`;
    }
    if (control.errors?.['reserveGreaterThanStartingBid']) {
      return 'Reserve price must be greater than starting bid.';
    }
    return '';
  }

  queryById(auctionId: string): void {
    this.auth.queryService("auction/" + auctionId, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.auctionData = data.data;
      } else {
        this.notifier.notify('error', 'Auction not found');
        this.router.navigate(['../'], { relativeTo: this.route });
      }
    }).catch((err) => {
      console.error('Error fetching auction:', err);
      this.notifier.notify('error', 'Error loading auction');
    });
  }

  queryLots(): void {
    if (!this.auctionIdValue) return;
    
    this.auth.queryService(`auction/${this.auctionIdValue}/lots`, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.lotsList = data.data;
        this.refreshSelectedLotForBid();
      } else {
        this.lotsList = [];
      }
    }).catch((err) => {
      console.error('Error fetching lots:', err);
      this.lotsList = [];
    });
  }

  queryAssets(): void {
    this.auth.queryService("assets", {}).then((data: any) => {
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

  queryBidders(): void {
    this.auth.queryService("bidder", {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.availableBidders = Array.isArray(data.data) ? data.data : [];
      } else if (Array.isArray(data)) {
        this.availableBidders = data;
      } else {
        this.availableBidders = [];
      }
    }).catch((err) => {
      console.error('Error fetching bidders:', err);
      this.availableBidders = [];
    });
  }

  openLotModal(isEdit: boolean = false): void {
    if (!isEdit && !this.canAddLot()) {
      return;
    }

    if (!isEdit) {
      this.lotForm.get('assetId')?.enable();
      this.lotForm.reset();
      this.lotForm.patchValue({
        status: 'PENDING',
        auctionId: this.auctionIdValue
      });
    }
    this.modalRef = this.modalService.open(this.lotModalTemplate, {
      size: 'lg',
      backdrop: 'static',
      keyboard: false
    });
  }

  closeLotModal(): void {
    if (this.modalRef) {
      this.modalRef.close();
      this.modalRef = null;
    }
    this.lotForm.get('assetId')?.enable();
    this.lotForm.reset();
  }

  submitLot(): void {
    if (this.lotForm.invalid) {
      this.lotForm.markAllAsTouched();
      return;
    }

    let value = this.lotForm.getRawValue();
    value.auctionId = this.auctionIdValue;

    if (value.lotId) {
      // Update existing lot
      this.auth.updateService("auction/lot/" + value.lotId, value).then((data: any) => {
        if (data && data.code === '0000') {
          this.notifier.notify('success', 'Lot updated successfully');
          this.closeLotModal();
          this.queryLots();
        } else {
          this.notifier.notify('error', data?.message || 'Failed to update lot');
        }
      }).catch((err) => {
        console.error('Error updating lot:', err);
        this.notifier.notify('error', 'Error updating lot');
      });
    } else {
      // Create new lot
      this.auth.createService(`auction/${this.auctionIdValue}/lot`, value).then((data: any) => {
        if (data && data.code === '0000') {
          this.notifier.notify('success', 'Lot added successfully');
          this.closeLotModal();
          this.queryLots();
        } else {
          this.notifier.notify('error', data?.message || 'Failed to add lot');
        }
      }).catch((err) => {
        console.error('Error adding lot:', err);
        this.notifier.notify('error', 'Error adding lot');
      });
    }
  }

  editLot(lot: any): void {
    try {
      if (!lot || !lot.lotId) {
        this.notifier.notify('error', 'Invalid lot data');
        return;
      }
      console.log('Editing lot:', lot);
      // Open modal first
      if (!this.lotModalTemplate) {
        console.error('Lot modal template not found');
        this.notifier.notify('error', 'Modal template not initialized');
        return;
      }
      this.modalRef = this.modalService.open(this.lotModalTemplate, {
        size: 'lg',
        backdrop: 'static',
        keyboard: false
      });
      // Patch values after modal opens
      setTimeout(() => {
        if (this.lotForm) {
          this.lotForm.patchValue({
            lotId: lot.lotId,
            lotNumber: lot.lotNumber || '',
            assetId: lot.assetId || '',
            startingBid: lot.startingBid || '',
            reservePrice: lot.reservePrice || '',
            currentBid: lot.currentBid || '',
            status: lot.status || 'PENDING',
            description: lot.description || '',
            notes: lot.notes || ''
          });
          this.lotForm.get('assetId')?.disable({ emitEvent: false });
        }
      }, 100);
    } catch (error: any) {
      console.error('Error in editLot:', error);
      this.notifier.notify('error', 'Error opening edit modal: ' + (error?.message || 'Unknown error'));
    }
  }

  deleteLot(lot: any): void {
    if (confirm('Are you sure you want to delete this lot?')) {
      this.auth.deleteService("auction/lot", lot.lotId).then((data: any) => {
        this.notifier.notify('success', 'Lot deleted successfully');
        this.queryLots();
      }).catch((err) => {
        console.error('Error deleting lot:', err);
        this.notifier.notify('error', 'Error deleting lot');
      });
    }
  }

  completeAuction(): void {
    if (!this.auctionIdValue || this.auctionData?.status === 'COMPLETED') {
      return;
    }

    this.completingAuction = true;
    this.auth.createService(`auction/${this.auctionIdValue}/complete`, {}).then((data: any) => {
      if (data && data.code === '0000') {
        this.notifier.notify('success', 'Auction completed successfully');
        this.modalService.dismissAll();
        this.queryById(this.auctionIdValue);
      } else {
        this.notifier.notify('error', data?.message || 'Failed to complete auction');
      }
    }).catch((err) => {
      console.error('Error completing auction:', err);
      this.notifier.notify('error', 'Error completing auction');
    }).finally(() => {
      this.completingAuction = false;
    });
  }

  openCompleteAuctionModal(content: any): void {
    if (!this.auctionIdValue || this.auctionData?.status === 'COMPLETED') {
      return;
    }

    this.completingAuction = false;
    this.modalService.open(content, {
      ariaLabelledBy: 'auction-complete-modal-title',
      size: 'sm',
      backdrop: 'static'
    });
  }

  getAssetName(assetId: string): string {
    const asset = this.availableAssets.find((a: any) => a.assetId === assetId);
    return asset ? asset.assetName : assetId;
  }

  getBidderName(bidderId: string): string {
    const bidder = this.availableBidders.find((b: any) => b.bidderId === bidderId);
    return bidder ? `${bidder.firstName} ${bidder.lastName}` : bidderId;
  }

  openBidModal(lot: any): void {
    this.selectedLotForBid = lot;
    this.bidForm.reset();
    this.setupBidAmountValidators();
    this.bidForm.patchValue({
      bidAmount: getMinimumBidAmount(lot)
    });
    this.modalRef = this.modalService.open(this.bidModalTemplate, {
      size: 'md',
      backdrop: 'static',
      keyboard: false
    });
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
    if (!this.selectedLotForBid?.lotId) {
      return;
    }

    const updatedLot = this.lotsList.find(
      (lot: any) => lot.lotId === this.selectedLotForBid.lotId
    );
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

    const bidData = {
      lotId: this.selectedLotForBid.lotId,
      bidderId: this.bidForm.value.bidderId,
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

    this.auth.createService(`auction/lot/${this.selectedLotForBid.lotId}/bid`, bidData).then((data: any) => {
      if (data && data.code === '0000') {
        this.notifier.notify('success', 'Bid placed successfully');
        this.closeBidModal();
        this.queryLots(); // Refresh lots to update current bid
      } else {
        this.notifier.notify('error', data?.message || 'Failed to place bid');
      }
    }).catch((err) => {
      console.error('Error placing bid:', err);
      this.notifier.notify('error', err?.message || 'Error placing bid');
    });
  }

  viewBids(lot: any): void {
    try {
      if (!lot || !lot.lotId) {
        this.notifier.notify('error', 'Invalid lot data');
        return;
      }
      console.log('Viewing bids for lot:', lot);
      this.selectedLotForBid = lot;
      // Check if modal template exists
      if (!this.bidsModalTemplate) {
        console.error('Bids modal template not found');
        this.notifier.notify('error', 'Modal template not initialized');
        return;
      }
      // Open modal first
      this.modalRef = this.modalService.open(this.bidsModalTemplate, {
        size: 'lg',
        backdrop: 'static',
        keyboard: false
      });
      // Load bids after modal opens
      this.loadBidsForLot(lot.lotId);
    } catch (error: any) {
      console.error('Error in viewBids:', error);
      this.notifier.notify('error', 'Error opening bids modal: ' + (error?.message || 'Unknown error'));
    }
  }

  loadBidsForLot(lotId: string): void {
    if (!lotId) {
      console.error('Lot ID is required');
      this.bidsForLot = [];
      return;
    }
    this.auth.queryService(`auction/lot/${lotId}/bids`, {}).then((data: any) => {
      if (data && data.code === '0000' && data.data) {
        this.bidsForLot = Array.isArray(data.data) ? data.data : [];
        // Sort by bid amount descending
        this.bidsForLot.sort((a: any, b: any) => {
          const amountA = a.bidAmount || 0;
          const amountB = b.bidAmount || 0;
          return amountB - amountA;
        });
      } else {
        this.bidsForLot = [];
        if (data && data.message) {
          console.log('No bids found:', data.message);
        }
      }
    }).catch((err) => {
      console.error('Error fetching bids:', err);
      this.notifier.notify('error', 'Error loading bids: ' + (err?.message || 'Unknown error'));
      this.bidsForLot = [];
    });
  }

  closeBidsModal(): void {
    if (this.modalRef) {
      this.modalRef.close();
      this.modalRef = null;
    }
    this.selectedLotForBid = null;
    this.bidsForLot = [];
  }

  canPlaceBid(lot: any): boolean {
    return lot.status === 'ACTIVE' && 
           this.auctionData?.status === 'IN_PROGRESS';
  }

  canAddLot(): boolean {
    const status = this.auctionData?.status;
    return status === 'SCHEDULED' || status === 'IN_PROGRESS';
  }

  goBack(): void {
    const lang = this.route.snapshot.params['language'] || 'en';
    this.router.navigate([`/${lang}/home/auction`]);
  }

  getAuctionStatusClass(status: string): string {
    if (status === 'COMPLETED') return 'auction-detail-badge-success';
    if (status === 'IN_PROGRESS') return 'auction-detail-badge-warning';
    if (status === 'SCHEDULED') return 'auction-detail-badge-info';
    if (status === 'CANCELLED') return 'auction-detail-badge-danger';
    return '';
  }

  getLotStatusClass(status: string): string {
    if (status === 'SOLD') return 'auction-detail-badge-success';
    if (status === 'ACTIVE') return 'auction-detail-badge-warning';
    if (status === 'PENDING') return 'auction-detail-badge-secondary';
    if (status === 'UNSOLD') return 'auction-detail-badge-danger';
    if (status === 'WITHDRAWN') return 'auction-detail-badge-secondary';
    return '';
  }

}
