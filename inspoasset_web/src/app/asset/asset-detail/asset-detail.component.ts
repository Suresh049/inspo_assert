import { ChangeDetectorRef, Component, OnDestroy, OnInit, TemplateRef } from '@angular/core';

import { ActivatedRoute, Router } from '@angular/router';

import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { Validators, FormControl, FormBuilder, FormGroup, FormArray, AbstractControl, ValidationErrors } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
// import Highcharts = require('highcharts');
import { HighchartsChartModule } from 'highcharts-angular';
import * as Highcharts from 'highcharts';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';
import { FeatureConfigService } from '../../services/feature-config.service';
import { WorkflowService } from '../../services/workflow.service';
import { AuditService } from '../../services/audit.service';
import { DisposalRecordService } from '../../services/disposal-record.service';
import { DisposalEligibilityService } from '../../services/disposal-eligibility.service';
import { DisposalRecord, DisposalEligibilityResult } from '../../models/disposal.model';
import { Inspection } from '../../models/inspection.model';
import { formatIncidentTypeLabel, isNonScheduledIncidentType, isScheduledIncidentType } from '../../incident/incident-type.util';

@Component({
  selector: 'app-asset-detail',
  templateUrl: './asset-detail.component.html',
  styleUrls: ['./asset-detail.component.scss']
})
export class AssetDetailComponent implements OnInit, OnDestroy {

  langRoute: any;
  asset: any;
  public cloneform: any;
  public transferform: any;
  public associateform: FormGroup | any;
  assets: any
  incident: any = [];
  public rowData = [];
  isShownHd: boolean = false;

  assetId : string = "";
  readonly defaultAssetImage = '/assets/images/avatar/avatar-1.png';
  /** Max image size for asset photo (aligned with inspection evidence images). */
  readonly maxAssetImageBytes = 20 * 1024 * 1024;
  assetImageUploading = false;
  assetImagePreviewUrl = this.defaultAssetImage;
  private assetImageObjectUrl: string | null = null;
  private assetImageLoadSequence = 0;
  /** Placeholder images when asset has no image – stable per assetId */
  readonly placeholderImages = [
    '/assets/images/assets_images/a1.png',
    '/assets/images/assets_images/a2.png',
    '/assets/images/assets_images/a3.png',
    '/assets/images/assets_images/a4.png',
    '/assets/images/assets_images/a5.png',
    '/assets/images/assets_images/a6.png',
    '/assets/images/assets_images/a7.png',
    '/assets/images/assets_images/a8.png',
    '/assets/images/assets_images/a9.png',
    '/assets/images/assets_images/a11.png',
    '/assets/images/assets_images/a12.png'
  ];
  uploadForm: any;
  paginationNo: any;

  warrantyForm!: FormGroup;
  warrantySelectedFiles: File[] = [];
  viewWarrantyRow: any = null;
  warrantyAttachmentPreviews: Record<string, { previewUrl: string; loading: boolean }> = {};
  private warrantyAttachmentPreviewObjectUrls: string[] = [];
  insuranceForm !: FormGroup;
  /** Link Insurance popup options (excludes rows already linked on this asset — see insuranceData). */
  linkInsuranceDropdownOptions: any[] = [];
  contractForm!: FormGroup;
  spareForm!: FormGroup;
  donateAssetForm!: FormGroup;
  brokenAssetForm!: FormGroup;
  disposeAssetForm!: FormGroup;
  repairAssetForm!: FormGroup;
  lostAssetForm!: FormGroup;
  sellAssetForm!: FormGroup;
  documentsForm!: FormGroup;
  assetDocuments: any[] = [];
  viewDocumentRow: any = null;
  viewDocumentPreviewUrl = '';
  viewDocumentPreviewSourceUrl = '';
  viewDocumentPreviewLoading = false;
  documentMediaPreviewOpen = false;
  documentMediaPreviewType: 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | null = null;
  documentMediaPreviewUrl = '';
  documentMediaPreviewPdfSrc: string | Uint8Array | null = null;
  documentMediaPreviewPdfIframeUrl: SafeResourceUrl | null = null;
  documentMediaPreviewLoading = false;
  private viewDocumentPreviewObjectUrl: string | null = null;
  private pdfPreviewDataCache: Record<string, Uint8Array> = {};
  private readonly documentMediaPreviewBodyClass = 'asset-document-media-preview-active';
  readonly documentDescriptionMaxLength = 500;
  searchEnquiry: any
  p: any;
  linkAssetForm: any;
  linkedAssetData: any[] = [];
  spareData: any;
  selectedSpare : any;
  assetDetails: any;
  caseData: any;
  assetServiceList: any[] = [];
  showServiceModal = false;
  editModeService = false;
  selectedServiceRow: any = null;
  deletingServiceType = false;
  spareIdToDelete: string | null = null;
  deletingSpare = false;

  pendingUnlinkKind: 'insurance' | 'case' | 'contract' | 'asset' | null = null;
  pendingUnlinkId: string | null = null;
  unlinkConfirmTitle = '';
  unlinkConfirmMessage = '';
  unlinkingPending = false;
  serviceTypes: any[] = [];
  vendors: any[] = [];
  serviceStatusOptions = [
    { value: 'Active', label: 'Active' },
    { value: 'Inactive', label: 'Inactive' }
  ];
  serviceRecordForm!: FormGroup;
  caseLinkForm!: FormGroup;
  availableCases: any = [];
  spareDeleteReason: 'RETURN_TO_STOCK' | 'DAMAGED' = 'RETURN_TO_STOCK';

  // New lifecycle management features
  conditionData: any[] = [];
  conditionForm!: FormGroup;
  valuationData: any[] = [];
  valuationForm!: FormGroup;
  lifecycleStatusData: any[] = [];
  lifecycleStatusForm!: FormGroup;
  custodyTransferData: any[] = [];
  custodyTransferForm!: FormGroup;
  ownershipData: any[] = [];
  ownershipForm!: FormGroup;

  // Feature flags
  showConditionTab: boolean = false;
  showValuationTab: boolean = false;
  showLifecycleTab: boolean = false;
  showCustodyTab: boolean = false;
  showOwnershipTab: boolean = false;

  // Store previous asset state for change detection
  private previousAssetState: any = null;

  // Disposal form enhancements
  disposalMethods: any[] = [];
  eligibilityResult: DisposalEligibilityResult | null = null;
  checkingEligibility = false;
  selectedDisposalMethod: any = null;
  availableAuctions: any[] = [];
  availableLots: any[] = [];

  assetInspections: Inspection[] = [];
  assetAttributes: any[] = [];

  private readonly inspectionShortDateFormatter = new Intl.DateTimeFormat(undefined, {
    year: 'numeric',
    month: 'numeric',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
    hour12: true
  });

  formatIncidentTypeLabel = formatIncidentTypeLabel;
  isScheduledIncidentType = isScheduledIncidentType;
  isNonScheduledIncidentType = isNonScheduledIncidentType;

  private readonly notify !: NotifierService;
  constructor(private auth: AuthService, private fb: FormBuilder, private router: Router, private lang: LangService,
    private notifierService : NotifierService , private route: ActivatedRoute, private datePipe: DatePipe, private modalService: NgbModal,
    private featureConfig: FeatureConfigService, private workflowService: WorkflowService, private auditService: AuditService,
    private disposalRecordService: DisposalRecordService, private disposalEligibilityService: DisposalEligibilityService,
    private sanitizer: DomSanitizer, private cdr: ChangeDetectorRef) {
      this.notify = notifierService;
      this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.assetId = params["assetId"];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
      if (this.assetId) {
        this.queryIncident(this.assetId);
        this.loadAssetInspections();
      }
    })
  }

  backToList(): void {
    const lang = this.lang.getLanguage();
    this.router.navigate(['/', lang, 'home', 'asset-list']);
  }

  getPlaceholderImage(row: any): string {
    const id = (row?.assetId ?? row ?? '').toString();
    let hash = 0;
    for (let i = 0; i < id.length; i++) {
      hash = ((hash << 5) - hash) + id.charCodeAt(i);
      hash |= 0;
    }
    const index = Math.abs(hash) % this.placeholderImages.length;
    return this.placeholderImages[index];
  }

  /** Coerce cost/salvageValue/assetLife/depreciateRate to API types: cost Integer, salvageValue Double, assetLife Integer, depreciateRate Integer */
  private coerceAssetPayloadForApi(p: any): void {
    if (p == null) return;
    if (p.cost !== undefined && p.cost !== null && p.cost !== '') {
      const n = parseInt(String(p.cost).trim(), 10);
      p.cost = isNaN(n) ? null : n;
    }
    if (p.salvageValue !== undefined && p.salvageValue !== null && p.salvageValue !== '') {
      const n = parseFloat(String(p.salvageValue).trim());
      p.salvageValue = isNaN(n) ? null : n;
    }
    if (p.assetLife !== undefined && p.assetLife !== null && p.assetLife !== '') {
      const n = parseInt(String(p.assetLife).trim(), 10);
      p.assetLife = isNaN(n) ? null : n;
    }
    if (p.depreciateRate !== undefined && p.depreciateRate !== null && p.depreciateRate !== '') {
      const n = parseInt(String(p.depreciateRate).trim(), 10);
      p.depreciateRate = isNaN(n) ? null : n;
    }
  }

  /** Current or latest valuation for header display */
  getHeaderValuation(): { valuationAmount: number; currency: string } | null {
    if (!this.valuationData?.length) return null;
    const current = this.valuationData.find((v: any) => v.isCurrent);
    if (current) return { valuationAmount: current.valuationAmount, currency: current.currency };
    const sorted = [...this.valuationData].sort((a: any, b: any) => {
      const dA = a.valuationDate ? new Date(a.valuationDate).getTime() : 0;
      const dB = b.valuationDate ? new Date(b.valuationDate).getTime() : 0;
      return dB - dA;
    });
    const latest = sorted[0];
    return latest ? { valuationAmount: latest.valuationAmount, currency: latest.currency } : null;
  }

  /** Depreciation at-a-glance for summary card */
  getDepreciationSummary(): { enabled: boolean; method?: string; assetLife?: string; salvageValue?: string; dateAcquired?: string; currentBookValue?: number } | null {
    const a = this.asset?.data ?? this.asset;
    if (!a) return null;
    const enabled = a.depreciation === true || a.depreciation === 'true';
    const summary: any = { enabled };
    if (enabled) {
      if (a.depreciationMethod) summary.method = a.depreciationMethod;
      if (a.assetLife != null && a.assetLife !== '') summary.assetLife = String(a.assetLife) + ' mo';
      if (a.salvageValue != null && a.salvageValue !== '') summary.salvageValue = String(a.salvageValue);
      if (a.dateAcquired) summary.dateAcquired = a.dateAcquired;
      const depList = this.deperations?.depreciations;
      if (Array.isArray(depList) && depList.length > 0) {
        const latest = depList[depList.length - 1];
        const bv = latest?.assetValue ?? latest?.bookValue;
        if (bv != null) summary.currentBookValue = Number(bv);
      }
    }
    return summary;
  }

  isDepreciationEnabled(): boolean {
    const a = this.asset?.data ?? this.asset;
    return a?.depreciation === true || a?.depreciation === 'true';
  }

  /** Warranty status line for summary */
  getWarrantySummary(): string {
    const list = this.warrantyData;
    if (!list?.length) return 'No warranty';
    const withExpiry = list.filter((w: any) => w?.expiryDate).map((w: any) => ({ d: new Date(w.expiryDate).getTime(), expiry: w.expiryDate }));
    if (withExpiry.length === 0) return list.length + ' warranty record(s)';
    withExpiry.sort((a: any, b: any) => b.d - a.d);
    const latest = withExpiry[0];
    const now = Date.now();
    const formatted = latest.expiry ? this.datePipe.transform(latest.expiry, 'dd-MM-yyyy') : '';
    return latest.d >= now ? 'Active until ' + formatted : 'Expired';
  }

  /** Insurance status line for summary */
  getInsuranceSummary(): string {
    const list = this.insuranceData;
    if (!list?.length) return 'No insurance';
    return list.length + ' policy(ies)';
  }

  /** Contract status line for summary */
  getContractSummary(): string {
    const list = this.contractData;
    if (!list?.length) return 'No contract';
    return list.length + ' contract(s)';
  }

  /** Next service due from service records */
  getNextServiceDue(): string | null {
    const list = this.assetServiceList;
    if (!list?.length) return null;
    const withDue = list
      .filter((s: any) => s?.nextDueDate)
      .map((s: any) => ({ d: new Date(s.nextDueDate).getTime(), date: s.nextDueDate }));
    if (withDue.length === 0) return null;
    withDue.sort((a: any, b: any) => a.d - b.d);
    const next = withDue.find((x: any) => x.d >= Date.now());
    return next ? next.date : (withDue[0]?.date ?? null);
  }

  ngOnInit(): void {
    this.query(this.assetId);
    this.queryAll();
    this.queryAssetDetails();
    this.loadDisposalMethods();
    this.loadAuctions();
    // this.queryAssetMasterData();
    // this.querySpareData();
    this.fromValidationassociateform();
    this.queryNotification(this.assetId);
    this.querydeperation(this.assetId);
    this.queryAssetHistoryByAstId(this.assetId);
    this.queryAssetAudit(this.assetId);
    this.queryAssetAuditByAstId(this.assetId);
    this.querybuildings();
    // this.querybranch();
    // this.querydepartment();
    // this.queryrooms();
    // this.querysourcefund();
    // this.queryInsurance();
    // this.queryWarranty();
    // this.queryContract();
    this.formGroupIntiate();
    this.queryAssetDocuments();
    this.queryWarranty();
    this.queryCaseData();
    this.queryAvailableCases();
    this.queryLinkedAssets();
    this.loadAssetAttributes();
    this.queryValuationHistory();

  }

  ngOnDestroy(): void {
    this.releaseAssetImageObjectUrl();
    this.releaseViewDocumentPreviewUrl();
    this.closeAssetDocumentMediaPreview();
  }

  loadAssetInspections(): void {
    if (!this.assetId) {
      this.assetInspections = [];
      return;
    }
    this.auth.openSpinner();
    this.auth.queryService('inspection/asset/' + this.assetId, {}).then((data: any) => {
      this.auth.closeSpinner();
      const rows = Array.isArray(data) ? data : (data?.data ?? data?.content ?? []);
      this.assetInspections = Array.isArray(rows) ? rows : [];
    }).catch(() => {
      this.auth.closeSpinner();
      this.assetInspections = [];
    });
  }

  displayInspectionFormNames(row: Inspection): string {
    const formData = Array.isArray(row?.formData) ? row.formData : [];
    const names = formData
      .map((f: any) => (f?.name ?? '').toString().trim())
      .filter((n: string) => n && n !== 'undefined' && n !== 'null');
    if (names.length) {
      return names.join(', ');
    }

    const legacyName = (row?.formName ?? '').toString().trim();
    if (legacyName && legacyName !== 'undefined' && legacyName !== 'null') {
      return legacyName;
    }

    const formIds = Array.isArray(row?.formIds) ? row.formIds : [];
    if (formIds.length) {
      return formIds.join(', ');
    }

    const formId = (row?.formId ?? '').toString().trim();
    return formId || '—';
  }

  displayInspectionScheduledDate(value: string | null | undefined): string {
    const parsed = this.parseInspectionListDate(value);
    if (!parsed) {
      return '—';
    }
    return this.inspectionShortDateFormatter.format(parsed);
  }

  displayInspectionStatus(status: string | null | undefined): string {
    if (status == null || status === '') {
      return '—';
    }
    return String(status).replace(/_/g, ' ');
  }

  getInspectionStatusClass(status: string | null | undefined): string {
    if (status === 'COMPLETED') {
      return 'asset-detail-badge-success';
    }
    if (status === 'CANCELLED') {
      return 'asset-detail-badge-secondary';
    }
    return 'asset-detail-badge-primary';
  }

  getInspectionInspectorName(row: Inspection): string {
    return row?.inspectorName || row?.inspectorId || '—';
  }

  displayInspectionType(row: Inspection | null | undefined): string {
    if (row?.scheduled === true) {
      return 'Preventive';
    }
    if (row?.scheduled === false) {
      return 'Breakdown';
    }
    const type = (row?.inspectionType ?? '').toString().trim();
    return type || '—';
  }

  getIncidentAssetName(item: any): string {
    return item?.assetName || this.asset?.assetName || this.asset?.data?.assetName || '—';
  }

  private parseInspectionListDate(value: string | null | undefined): Date | null {
    if (!value) {
      return null;
    }

    const raw = String(value).trim();
    const match = raw.match(/^(\d{4})-(\d{2})-(\d{2})[T\s](\d{2}):(\d{2})(?::(\d{2}))?/);
    if (match) {
      const [, y, mo, d, h, mi, s] = match;
      return new Date(Number(y), Number(mo) - 1, Number(d), Number(h), Number(mi), Number(s || 0));
    }

    const dateOnly = raw.match(/^(\d{4})-(\d{2})-(\d{2})$/);
    if (dateOnly) {
      const [, y, mo, d] = dateOnly;
      return new Date(Number(y), Number(mo) - 1, Number(d));
    }

    const dt = new Date(raw);
    return Number.isNaN(dt.getTime()) ? null : dt;
  }

  openIncidentDetail(item: any): void {
    const lang = this.lang.getLanguage();
    const assetId = String(item?.assetId ?? this.assetId ?? '');
    const queryParams: Record<string, string> = {
      incidentId: String(item?.incidentId ?? ''),
      assetId
    };
    const inspectionId = item?.inspectionId != null ? String(item.inspectionId).trim() : '';
    if (inspectionId && inspectionId !== 'undefined' && inspectionId !== 'null') {
      queryParams['inspectionId'] = inspectionId;
    }
    this.router.navigate(['/', lang, 'home', 'incident-details'], {
      queryParams,
      state: { returnToAssetDetail: true, assetId }
    });
  }

  openInspectionDetail(row: Inspection): void {
    if (!row?.inspectionId) {
      return;
    }
    const lang = this.lang.getLanguage() || 'en';
    this.router.navigate([`/${lang}/home/inspection/${row.inspectionId}`], {
      state: {
        inspectionListBrowse: true,
        returnToAssetDetail: true,
        assetId: this.assetId
      }
    });
  }

  loadAssetAttributes(): void {
    if (!this.assetId) return;
    this.auth.queryService('asset/' + this.assetId + '/attributes', {}).then((data: any) => {
      this.assetAttributes = Array.isArray(data) ? data : (data?.data ?? []);
    }).catch(() => {
      this.assetAttributes = [];
    });
  }

  formGroupIntiate() {

    this.donateAssetForm = this.fb.group({
      donatedOn: ['', [Validators.required]],
      donateTo: ['', [Validators.required]],
      value: ['', [Validators.required]],
      deductible : ['', [Validators.required]],
      notes: ['', [Validators.required]],
    });

    this.repairAssetForm  = this.fb.group({
      scheduledOn : ['', [Validators.required]],
      assignedTo : ['', [Validators.required]],
      completedOn : ['', [Validators.required]],
      cost : ['', [Validators.required]],
      notes: ['', [Validators.required]],
    });

    this.brokenAssetForm = this.fb.group({
      dateBroken: ['', [Validators.required]],
      notes: ['', [Validators.required]],
    });

    this.lostAssetForm = this.fb.group({
      lostDate: ['', [Validators.required]],
      notes: ['', [Validators.required]],
    });

    this.disposeAssetForm = this.fb.group({
      disposalMethodId: ['', [Validators.required]],
      disposalDate: ['', [Validators.required]],
      disposedTo: [''],
      estimatedValue: [''],
      recoveredValue: [''],
      notes: [''],
      // Auction-specific fields
      auctionId: [''],
      lotId: [''],
      // Transfer-specific fields
      transferTo: [''],
      transferReason: [''],
      // Destruction-specific fields
      destructionMethod: [''],
      destructionWitness: [''],
    });

    this.sellAssetForm = this.fb.group({
      saledOn: ['', [Validators.required]],
      soldTo: ['', [Validators.required]],
      amount : ['', [Validators.required]],
      notes: ['', [Validators.required]],
    });

    // Condition Assessment Form
    this.conditionForm = this.fb.group({
      conditionDate: ['', [Validators.required]],
      condition: ['', [Validators.required]],
      conditionScore: [''],
      assessedBy: [''],
      assessorName: [''],
      assessorTitle: [''],
      conditionNotes: [''],
      nextAssessmentDate: ['']
    });

    // Valuation Form
    this.valuationForm = this.fb.group({
      valuationDate: ['', [Validators.required]],
      valuationType: ['', [Validators.required]],
      valuationAmount: ['', [Validators.required]],
      currency: ['USD'],
      appraisedBy: [''],
      appraiserLicense: [''],
      valuationMethod: [''],
      valuationNotes: [''],
      nextValuationDate: ['']
    });

    // Lifecycle Status Form
    this.lifecycleStatusForm = this.fb.group({
      toStatus: ['', [Validators.required]],
      changeReason: ['', [Validators.required]],
      supportingDocumentId: ['']
    });

    // Custody Transfer Form
    this.custodyTransferForm = this.fb.group({
      transferDate: ['', [Validators.required]],
      fromCustodian: [''],
      fromCustodianName: [''],
      toCustodian: ['', [Validators.required]],
      toCustodianName: ['', [Validators.required]],
      transferReason: ['', [Validators.required]],
      locationFrom: [''],
      locationTo: [''],
      conditionAtTransfer: [''],
      witnessName: [''],
      witnessSignature: [''],
      transferDocumentId: [''],
      notes: ['']
    });

    // Ownership Form
    this.ownershipForm = this.fb.group({
      ownershipType: ['', [Validators.required]],
      ownerId: [''],
      ownerName: ['', [Validators.required]],
      ownershipStartDate: ['', [Validators.required]],
      ownershipDocumentId: [''],
      legalStatus: [''],
      transferReason: [''],
      notes: ['']
    });

    this.uploadForm = this.fb.group({
      file: [""],
    });

    this.transferform = this.fb.group({
      site: ['', [Validators.required]],
      fundingSource: ['', [Validators.required]],
      department: ['', [Validators.required]],
      building: ['', [Validators.required]],
      room: ['', [Validators.required]],
    });

    this.cloneform = this.fb.group({
      assetId: [null],
      assetName: ['', [Validators.required]],
      assetImage: [null],
      lastScannedDate: [null],
      description: [''],
      assetState: ['', [Validators.required]],
      manufacturer: ['', [Validators.required]],
      model: ['', [Validators.required]],
      serialNumber: ['', [Validators.required]],
      purchasedOn: ['', Validators.required],
      category: ['', [Validators.required]],
      site: ['', [Validators.required]],
      dateAcquired: ['', Validators.required],
      depreciationMethod: [''],
      salvageValue: [''],
      assetLife: [''],
      depreciation: [false],
      cost: ['', [Validators.required]],
      vendor: ['', [Validators.required]],
      assignedTo: ['', [Validators.required]],
      fundingSource: ['', [Validators.required]],
      department: ['', [Validators.required]],
      building: ['', [Validators.required]],
      room: ['', [Validators.required]],
      associate: [null]
    });

    this.warrantyForm = this.fb.group({
      warrantyName: [null, Validators.required],
      warrantyNumber: [null],
      expiryDate: [null, Validators.required],
      notes: [null],
      renewalReminderDays: [30, [Validators.min(0), Validators.max(365)]],
    });

    
    this.insuranceForm = this.fb.group({
      insurance: [null , Validators.required]

    });

    this.contractForm = this.fb.group({
      contract: [null , Validators.required]
    });

    this.serviceRecordForm = this.fb.group({
      serviceId: [null],
      assetId: [{ value: this.assetId || null, disabled: true }, Validators.required],
      serviceTypeId: [null, Validators.required],
      serviceDate: [null],
      status: ['Active', Validators.required],
      vendor: [null, Validators.required],
      cost: [null],
      description: [null, Validators.maxLength(500)]
    });

    this.spareForm = this.fb.group({
      spare : [null , Validators.required],
      partQuantity : [{ value: null, disabled: true }, [Validators.required, Validators.min(1), Validators.pattern(/^[0-9]+$/)]]
    });
    this.setupSpareFormValidation();

    this.caseLinkForm = this.fb.group({
      caseId: [null, Validators.required],
      linkReason: ['', Validators.required],
      status: ['ACTIVE']
    });

    this.documentsForm = this.fb.group({
      rows: this.fb.array([this.createDocumentRow()])
    });

    this.linkAssetForm = this.fb.group({
      linkedAssetId: [null, Validators.required]
    });


  }

  queryAssetDetails() {
    this.auth.queryService(`assetDetails`).then((response:any)=>{
      this.assetDetails = response.data;
      console.log("RESPONSE_ASSET_DETAILS " , this.assetDetails);
    }).catch((err) => {
      console.log(err);
    });

  }

  queryAll() {
    return this.auth
      .queryService(`asset-detail/${this.assetId}`)
      .then((response: any) => {
        if (response.code === '0001') {
          this.contractData = response.data.contract;
          this.spareData = response.data.spare;
          this.insuranceData = response.data.insurance;
          this.assetData = response.data.assets;
          const serviceMappings =
            response?.data?.serviceTypeMapping ?? response?.data?.service ?? response?.data?.serviceTypes;
          this.assetServiceList = Array.isArray(serviceMappings) ? serviceMappings : [];
          // Case data will be loaded separately via queryCaseData
          console.log(response);
        }
        return this.hydrateAssetVendorServiceList();
      })
      .catch((err) => {
        console.log(err);
      });
  }

  /** When the API returns vendor-service rows (with serviceId VS…), use them for the Service tab and status toggle. */
  private hydrateAssetVendorServiceList(): Promise<void> {
    if (!this.assetId) {
      return Promise.resolve();
    }
    return this.auth
      .queryService(`vendor-services/asset/${this.assetId}`, {})
      .then((res: any) => {
        const raw = res?.data;
        if (Array.isArray(raw) && raw.length > 0) {
          this.assetServiceList = raw;
        }
      })
      .catch(() => undefined);
  }

  private mapServiceMappingFromCreateResponse(response: any, fallbackServiceTypeId: any): any {
    const payload = response?.data ?? {};
    const serviceTypeId = payload?.serviceTypeId ?? fallbackServiceTypeId;
    const serviceTypeObj = this.serviceTypes.find((x: any) => x.serviceTypeId == serviceTypeId || x.id == serviceTypeId);
    return {
      ...payload,
      serviceTypeId,
      serviceType: payload?.serviceType ?? payload?.serviceTypeName ?? serviceTypeObj?.serviceType ?? serviceTypeObj?.serviceTypeName
    };
  }

  loadServiceTypesForAsset(): void {
    if (this.serviceTypes.length > 0) return;
    this.auth.queryService('serviceTypes', {}).then((data: any) => {
      if (data && (data.code === '0000' || data.code === 0) && data.data) {
        this.serviceTypes = Array.isArray(data.data) ? data.data : [];
      } else {
        this.serviceTypes = Array.isArray(data) ? data : [];
      }
    }).catch(() => { this.serviceTypes = []; });
  }

  loadVendorsForAssetService(): void {
    if (this.vendors.length > 0) return;
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.vendors = Array.isArray(data?.vendor) ? data.vendor : [];
    }).catch(() => { this.vendors = []; });
  }

  openServiceModal(): void {
    this.loadServiceTypesForAsset();
    this.loadVendorsForAssetService();
    this.editModeService = false;
    this.selectedServiceRow = null;
    this.serviceRecordForm.reset({
      serviceId: null,
      assetId: this.assetId || null,
      serviceTypeId: null,
      serviceDate: null,
      status: 'Active',
      vendor: null,
      cost: null,
      description: null
    });
    this.showServiceModal = true;
    this.toggleServiceModalBody(true);
  }

  openEditService(row: any): void {
    this.loadServiceTypesForAsset();
    this.loadVendorsForAssetService();
    this.editModeService = true;
    this.selectedServiceRow = row;
    this.serviceRecordForm.patchValue({
      serviceId: row?.serviceId || null,
      assetId: this.assetId || row?.assetId || null,
      serviceTypeId: row?.serviceTypeId || row?.serviceType?.serviceTypeId || row?.id || null,
      serviceDate: this.toDateInputValue(row?.serviceDate),
      status: this.normalizeServiceStatus(row?.status),
      vendor: row?.vendor || null,
      cost: row?.cost ?? null,
      description: row?.description || null
    });
    this.showServiceModal = true;
    this.toggleServiceModalBody(true);
  }

  closeServiceModal(): void {
    this.showServiceModal = false;
    this.editModeService = false;
    this.selectedServiceRow = null;
    this.toggleServiceModalBody(false);
  }

  toggleServiceModalBody(show: boolean): void {
    const el = document.getElementById('assetServiceModal');
    const body = document.getElementsByTagName('body')[0];
    if (show) {
      body?.classList?.add('modal-open');
      el?.classList?.remove('hide');
      el?.classList?.add('show');
    } else {
      body?.classList?.remove('modal-open');
      el?.classList?.remove('show');
      el?.classList?.add('hide');
    }
  }

  submitServiceRecord(): void {
    if (this.serviceRecordForm.invalid) {
      Object.keys(this.serviceRecordForm.controls).forEach((key) => {
        const c = this.serviceRecordForm.get(key);
        if (c instanceof FormControl) c.markAsTouched();
      });
      return;
    }
    const raw = { ...this.serviceRecordForm.getRawValue() };
    const payload: Record<string, unknown> = {
      assetId: this.assetId,
      serviceTypeId: raw.serviceTypeId,
      serviceDate: raw.serviceDate || null,
      status: raw.status,
      vendor: raw.vendor,
      cost: raw.cost,
      description: raw.description
    };

    this.auth.createService('vendorService', payload).then((data: any) => {
      if (data && (data.code === '0000' || data.code === '0001' || data.code === 0 || data.code === 200 || data.code === '200')) {
        this.hydrateAssetVendorServiceList().finally(() => {
          this.notify.notify('success', 'Service created successfully');
          this.closeServiceModal();
        });
      } else {
        this.notify.notify('error', data?.message || 'Unable to create service');
      }
    }).catch(() => this.notify.notify('error', 'Error creating service'));
  }

  /** Vendor-service primary id for DELETE /vendorService/{id} (e.g. VS037). Never use VST… service-type ids. */
  getVendorServiceRecordId(row: any): string | null {
    const explicit = row?.serviceId ?? row?.vendorServiceId;
    if (explicit != null && String(explicit).trim() !== '') {
      return String(explicit).trim();
    }
    const id = row?.id;
    if (id != null && String(id).trim() !== '') {
      const s = String(id).trim();
      if (this.isVendorServicePrimaryIdShape(s)) {
        return s;
      }
    }
    return null;
  }

  private isVendorServicePrimaryIdShape(value: string): boolean {
    const u = value.toUpperCase();
    return u.startsWith('VS') && !u.startsWith('VST');
  }

  isVendorServiceActive(row: any): boolean {
    const s = String(row?.status ?? 'Active').trim().toLowerCase();
    return s !== 'inactive';
  }

  isVendorServiceToggleDisabled(row: any): boolean {
    return this.deletingServiceType || !this.getVendorServiceRecordId(row);
  }

  /**
   * DELETE vendorService/{id} toggles Active ↔ Inactive on the server (no serviceTypeMapping call).
   */
  onVendorServiceStatusToggle(event: Event, row: any): void {
    const input = event.target as HTMLInputElement;
    const wantActive = input.checked;
    const vendorServiceId = this.getVendorServiceRecordId(row);
    if (!vendorServiceId) {
      input.checked = this.isVendorServiceActive(row);
      this.notify.notify('error', 'Missing vendor service id; reload the page or contact support.');
      return;
    }
    const prevStatus = row?.status ?? 'Active';
    row.status = wantActive ? 'Active' : 'Inactive';
    this.deletingServiceType = true;
    this.auth
      .deleteService('vendorService', vendorServiceId)
      .then((data: any) => {
        this.deletingServiceType = false;
        const code = data?.code;
        const ok =
          data &&
          (code === '0000' ||
            code === '0001' ||
            code === 0 ||
            code === 200 ||
            code === '200' ||
            (code === undefined && data.data != null));
        if (!ok) {
          row.status = prevStatus;
          input.checked = this.isVendorServiceActive(row);
          this.notify.notify('error', data?.message || 'Unable to update service status');
          return;
        }
        const updated = data?.data;
        if (updated && updated.status != null) {
          row.status = updated.status;
        }
        input.checked = this.isVendorServiceActive(row);
        this.notify.notify('success', data?.message || 'Service status updated');
      })
      .catch(() => {
        this.deletingServiceType = false;
        row.status = prevStatus;
        input.checked = this.isVendorServiceActive(row);
        this.notify.notify('error', 'Error updating service status');
      });
  }

  getServiceTypeLabelService(serviceTypeId: any): string {
    if (serviceTypeId == null) return '-';
    const s = this.serviceTypes.find((x: any) => x.serviceTypeId == serviceTypeId || x.id == serviceTypeId);
    return s?.serviceType ?? s?.serviceTypeName ?? String(serviceTypeId);
  }

  private toDateInputValue(val: any): string {
    if (!val) return '';
    const d = new Date(val);
    if (isNaN(d.getTime())) return '';
    return d.toISOString().slice(0, 10);
  }

  private normalizeServiceStatus(raw: any): string {
    const s = String(raw ?? '').trim().toLowerCase();
    if (s === 'inactive') return 'Inactive';
    return 'Active';
  }

  private mapServiceRecordFromCreateResponse(response: any, fallbackPayload: any): any {
    const payload = response?.data ?? response ?? {};
    const serviceTypeId = payload?.serviceTypeId ?? fallbackPayload?.serviceTypeId;
    const serviceTypeObj = this.serviceTypes.find((x: any) => x.serviceTypeId == serviceTypeId || x.id == serviceTypeId);
    return {
      ...payload,
      serviceId: payload?.serviceId ?? payload?.id,
      assetId: payload?.assetId ?? fallbackPayload?.assetId ?? this.assetId,
      serviceTypeId,
      serviceType: payload?.serviceType ?? payload?.serviceTypeName ?? serviceTypeObj?.serviceType ?? serviceTypeObj?.serviceTypeName,
      description: payload?.description ?? fallbackPayload?.description ?? '',
      vendor: payload?.vendor ?? fallbackPayload?.vendor ?? null,
      cost: payload?.cost ?? fallbackPayload?.cost ?? null,
      status: payload?.status ?? fallbackPayload?.status ?? 'Active',
      serviceDate: payload?.serviceDate ?? fallbackPayload?.serviceDate ?? null
    };
  }

  // querySpareData() {
  //   this.auth.queryService("spareList", {}).then((data: any) => {
  //     this.spareData = data;
  //   }).catch((err) => {
  //     console.log(err);
  //   });
  // }

querySpareData() {
  this.auth.queryService(`spareMapping/${this.assetId}`, {})
    .then((data: any) => {
      this.spareData = data; 
    })
    .catch((err) => {
      console.log(err);
    });
}
  getAvailableSpares(spareId : string){
    if(this.assetDetails && spareId != null){
      return this.assetDetails.availableSpare.find((val:any) => val.spareId === spareId)?.partQuantity;
    }
  }


  openacc() {
    const mdW = document.getElementById("associateform");
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }


  associatecloseModal() {
    const mdW = document.getElementById("associateform");
    const body = document.getElementsByTagName('body')[0];
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.associateform.reset();
  }

  openReqApt() {
    const mdW = document.getElementById("cloneform");
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeModal() {
    const mdW = document.getElementById("cloneform");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.removeHd();
  }

  transferOpen() {
    const mdW = document.getElementById("transferform");
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.transferform.reset();
  }

  transferCloseModal() {
    const mdW = document.getElementById("transferform");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.transferform.reset();

  }

  public fromValidationassociateform(): void {
    this.associateform = this.fb.group({
      assetId: [this.assetId],
      associate: ['', Validators.required]
    });
  }

  assetassociates: any;
  public queryassetassociate(): void {
    this.auth.queryService("assets", {}).then((data: any) => {
      this.assetassociates = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  purchasedOn: any;
  public query(assetId: string): void {
    this.auth.openSpinner();
    this.auth.queryService("asset/" + assetId, {}).then((data: any) => {
      this.auth.closeSpinner();
      // Store previous state before updating
      if (this.asset?.data) {
        this.previousAssetState = JSON.parse(JSON.stringify(this.asset.data));
      }
      this.asset = data;
      const assetDetails = data?.data ?? data;
      this.purchasedOn = this.cloneform.value.purchasedOn;
      let time_fmt = this.datePipe.transform(this.purchasedOn, "dd-MM-yyyy");
      this.cloneform.value.purchasedOn = time_fmt;
      console.log("value--> after", this.cloneform.value.purchasedOn);
      this.cloneform.patchValue(assetDetails);
      this.transferform.patchValue(assetDetails);
      this.setAssetImagePreview(assetDetails);
      const rawImg = (assetDetails?.assetImage ?? '').toString().trim();
      void this.setCloneImagePreview(rawImg || null);

      console.log("value--> transfer", this.transferform.value);

      this.cloneform.value.time = time_fmt;
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  private async setAssetImagePreview(assetDetails: any): Promise<void> {
    const currentSequence = ++this.assetImageLoadSequence;
    const imageUrl = (assetDetails?.assetImage || '').toString().trim();
    if (!imageUrl) {
      this.releaseAssetImageObjectUrl();
      this.assetImagePreviewUrl = this.getPlaceholderImage(assetDetails);
      return;
    }
    const normalized = this.auth.resolveFileDownloadUrl(imageUrl);
    const blobUrl = await this.auth.getImageBlobUrl(normalized || imageUrl);
    if (currentSequence !== this.assetImageLoadSequence) {
      if (blobUrl) URL.revokeObjectURL(blobUrl);
      return;
    }
    this.releaseAssetImageObjectUrl();
    if (blobUrl) {
      this.assetImageObjectUrl = blobUrl;
      this.assetImagePreviewUrl = blobUrl;
      return;
    }
    this.assetImagePreviewUrl = imageUrl;
  }

  private releaseAssetImageObjectUrl(): void {
    if (this.assetImageObjectUrl) {
      URL.revokeObjectURL(this.assetImageObjectUrl);
      this.assetImageObjectUrl = null;
    }
  }

  private async setCloneImagePreview(sourceUrl: string | null | undefined): Promise<void> {
    if (!sourceUrl) {
      this.releaseCloneImageObjectUrl();
      this.ImageURL = this.defaultAssetImage;
      return;
    }
    const normalized = this.auth.resolveFileDownloadUrl(sourceUrl);
    const blobUrl = await this.auth.getImageBlobUrl(normalized || sourceUrl);
    this.releaseCloneImageObjectUrl();
    if (blobUrl) {
      this.cloneImageObjectUrl = blobUrl;
      this.ImageURL = blobUrl;
      return;
    }
    this.ImageURL = normalized || sourceUrl;
  }

  private releaseCloneImageObjectUrl(): void {
    if (this.cloneImageObjectUrl) {
      URL.revokeObjectURL(this.cloneImageObjectUrl);
      this.cloneImageObjectUrl = null;
    }
  }




  assetData: any
  public queryassets(): void {
    this.auth.queryService("assets", {}).then((data: any) => {
      this.assetData = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  linechart: any;

  deperations: any = []


  valuesDep = [];
  public querydeperation(assetId: string): void {
    this.auth.queryService("depreciation/" + assetId, {}).then((data: any) => {
      this.deperations = data;
      
      // Extract data for chart
      let chartData: any[] = [];
      let categories: string[] = [];
      
      // Handle different response structures
      if (data && data.depreciations && Array.isArray(data.depreciations) && data.depreciations.length > 0) {
        // Structure: { depreciations: [{ year, depreciation, accDepreciation, assetValue }] }
        chartData = data.depreciations.map((d: any) => d.assetValue || d.depreciation || 0);
        categories = data.depreciations.map((d: any) => d.year || '');
      } else if (data && data.year && Array.isArray(data.year)) {
        // Structure: { year: [], values: [] }
        categories = data.year;
        chartData = data.values || data.depreciation || [];
      } else if (data && Array.isArray(data)) {
        // Structure: [{ year, depreciation, accDepreciation, assetValue }]
        chartData = data.map((d: any) => d.assetValue || d.depreciation || 0);
        categories = data.map((d: any) => d.year || '');
      }
      
      this.linechart = {
        series: [
          {
            showInLegend: false,
            name: 'Book Value',
            data: chartData,
            fillColor: {
              pattern: {
                color: "blue"
              }
            },
          }
        ],

        chart: {
          type: 'area',
          height: 250
        },

        title: {
          text: '',
        },

        xAxis: {
          categories: categories,
          title: {
            text: ""
          },
        },

        yAxis: {
          title: {
            text: ""
          },
        },

        plotOptions: {
          area: {
            fillOpacity: 0.5
          }
        },

        credits: {
          enabled: true
        }
      };
    }).catch((err) => {
      console.error('Error fetching depreciation data:', err);
      // Initialize empty chart on error
      this.linechart = {
        series: [{
          showInLegend: false,
          name: 'Book Value',
          data: [],
        }],
        chart: {
          type: 'area',
          height: 250
        },
        title: {
          text: '',
        },
        xAxis: {
          categories: [],
          title: {
            text: ""
          },
        },
        yAxis: {
          title: {
            text: ""
          },
        }
      };
    });
  }

  assethistory: any = []
  public queryassethistory(assetId: string): void {
    this.auth.queryService("assetHistory/" + assetId, {}).then((data: any) => {
      this.assethistory = data;
      console.log(data)
    }).catch((err) => {
      console.log(err);
    });
  }

  assetassociated: any = []
  public queryassetassociated(assetId: string): void {
    this.auth.queryService("associate/" + assetId, {}).then((data: any) => {
      this.assetassociated = data;
      console.log(data)
    }).catch((err) => {
      console.log(err);
    });
  }


  displayIncidentDate(item: any): string {
    const raw = isNonScheduledIncidentType(item?.incidentType)
      ? item?.createdOn
      : (item?.startDate ?? item?.scheduleDetails?.startDate);
    const formatted = this.toIncidentDateInputValue(raw);
    return formatted || '—';
  }

  private toIncidentDateInputValue(value: unknown): string {
    if (value == null || value === '') {
      return '';
    }
    const raw = String(value).trim();
    if (!raw) {
      return '';
    }
    return raw.length >= 10 ? raw.slice(0, 10) : raw;
  }

  formatIncidentPriority(value: string | null | undefined): string {
    const key = (value ?? '').toString().trim().toLowerCase();
    const labels: Record<string, string> = {
      low: 'Low',
      medium: 'Medium',
      high: 'High',
      critical: 'Critical'
    };
    return labels[key] ?? ((value ?? '').toString() || '—');
  }

  getIncidentAssignedName(item: any): string {
    return item?.assignedName || item?.assignTo || '—';
  }

  public queryIncident(assetId: string): void {
    if (!assetId) {
      this.incident = [];
      return;
    }
    this.auth.openSpinner();
    this.auth.queryService('asset-incident/' + assetId, {}).then((data: any) => {
      this.auth.closeSpinner();
      const rows = Array.isArray(data) ? data : (data?.data ?? data?.content ?? []);
      this.incident = Array.isArray(rows) ? rows : [];
    }).catch((err) => {
      this.auth.closeSpinner();
      this.incident = [];
      console.log(err);
    });
  }

  assetaudit: any;
  public queryAssetAudit(assetId: any): void {
    this.auth.openSpinner();
    this.auth.queryService("asset-audit/" + assetId, {}).then((data: any) => {
      this.auth.closeSpinner();
      this.assetaudit = data;
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }


  branchs: any;
  public querybranch(): void {
    this.auth.queryService("branchs", {}).then((data: any) => {
      this.branchs = data;
    }).catch((err) => {
      console.log(err);
    });
  }


  departments: any;
  public querydepartment(): void {
    this.auth.queryService("departments", {}).then((data: any) => {
      this.departments = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  buildings: any;
  public querybuildings(): void {
    this.auth.queryService("buildings", {}).then((data: any) => {
      this.buildings = data;
      console.log("data", data);
    }).catch((err) => {
      console.log(err);
    });
  }


  sourcefunds: any;
  public querysourcefund(): void {
    this.auth.queryService("funds", {}).then((data: any) => {
      this.sourcefunds = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  rooms: any;
  public queryrooms(): void {
    this.auth.queryService("rooms", {}).then((data: any) => {
      this.rooms = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  notification: any[] = [];

  queryNotification(assetId?: string): void {
    const id = assetId ?? this.assetId;
    if (!id) {
      this.notification = [];
      return;
    }
    this.auth
      .queryService(`asset-notification/${id}`)
      .then((data: any) => {
        this.notification = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      })
      .catch((err) => {
        console.log(err);
        this.notification = [];
      });
  }

  formatNotificationTitle(item: any): string {
    const raw = String(item?.title ?? item?.subject ?? '').trim();
    if (!raw) {
      return '—';
    }
    return raw.replace(/_/g, ' ');
  }

  getNotificationInspectionId(item: any): string | null {
    const raw = item?.inspectionId ?? item?.inspection_id;
    if (raw == null) {
      return null;
    }
    const id = String(raw).trim();
    if (!id || id === 'null' || id === 'undefined') {
      return null;
    }
    return id;
  }




  public update(row: any, form: any, e: any): void {

    row.assetName = form.value['assetName'];
    row.assetImage = this.imageMap['assetImage'] ?? form.value['assetImage'] ?? row.assetImage;
    row.description = form.value['description'];
    row.assetState = form.value['assetState'];
    row.manufacturer = form.value['manufacturer'];
    row.model = form.value['model'];
    row.serialNumber = form.value['serialNumber'];

    let a = form.value.purchasedOn
    this.latest_date = this.datePipe?.transform(a, 'YYYY-MM-ddThh:mm:ss');
    form.value.purchasedOn = this.latest_date;

    row.purchasedOn = form.value['purchasedOn'];
    row.category = form.value['category'];
    row.site = form.value['site'];
    row.purchasedFrom = form.value['purchasedFrom'];
    row.disposedDate = form.value['disposedDate'];
    row.dateAcquired = form.value['dateAcquired'];
    row.depreciationMethod = form.value['depreciationMethod'];
    row.salvageValue = form.value['salvageValue'];
    row.assetLife = form.value['assetLife'];
    row.depreciation = form.value['depreciation'];
    row.dueDate = form.value['dueDate'];
    row.lastScannedDate = form.value['lastScannedDate'];
    row.cost = form.value['cost'];
    row.assignedTo = form.value['assignedTo'];
    row.fundingSource = form.value['fundingSource'];
    row.department = form.value['department'];
    row.building = form.value['building'];
    row.room = form.value['room'];

    // Store previous state for change detection
    const previousState = this.previousAssetState || this.asset?.data || {};

    if (form != null && form.valid) {
      this.auth.updateService("asset", row).then((data: any) => {
        // Automatically track custody changes
        this.autoTrackCustodyChanges(previousState, row, 'UPDATE');
        e.closeModal(data);
      }).catch((err) => {
        console.log(err);
      });
    } else if (form != null) {
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }


  shownHd() {
    this.isShownHd = true;
    this.cloneform.controls["depreciationMethod"].setValidators([Validators.required]);
    this.cloneform.controls["depreciationMethod"].updateValueAndValidity();
    this.cloneform.controls["assetLife"].setValidators([Validators.required,]);
    this.cloneform.controls["assetLife"].updateValueAndValidity();
    this.cloneform.controls["salvageValue"].setValidators([Validators.required,]);
    this.cloneform.controls["salvageValue"].updateValueAndValidity();
    this.cloneform.controls["dateAcquired"].setValidators([Validators.required,]);
    this.cloneform.controls["dateAcquired"].updateValueAndValidity();
  }

  removeHd() {
    this.isShownHd = false;
    // this.cloneform.value.depreciationMethod = "";
    this.cloneform.value.depreciationMethod?.clearValidators();
    this.cloneform.value.depreciationMethod?.updateValueAndValidity();
    // this.cloneform.value.assetLife = "";
    this.cloneform.value.assetLife.clearValidators();
    this.cloneform.value.assetLife.updateValueAndValidity();
    // this.cloneform.value.salvageValue = "";
    this.cloneform.value.salvageValue.clearValidators();
    this.cloneform.value.salvageValue.updateValueAndValidity();
    // this.cloneform.value.dateAcquired = "";
    this.cloneform.value.dateAcquired.clearValidators();
    this.cloneform.value.dateAcquired.updateValueAndValidity();
  }

  masterData = { vendor: [], category: [], manufacturer: [], building: [], room: [], model: [], assignedTo: [], fundingSource: [], site: [], state: [], department: [] }

  public queryAssetMasterData(): void {
    this.auth.queryService("listValues", {}).then((data: any) => {
      this.masterData = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  latest_date: any;





  public saveForm() {

    if (this.cloneform.valid) {
      const payload = { ...this.cloneform.value };
      this.coerceAssetPayloadForApi(payload);
      this.auth.createService("asset", payload).then((data: any) => {

        let res = data;
        if (res.code == "0000") {
          this.closeModal();
        } else {
          this.cloneform.reset();
          this.closeModal();
        }
      }).catch((err) => {
        console.log(err);
      });

    } else if (this.cloneform != null) {
      Object.keys(this.cloneform.controls).forEach(field => {
        const control = this.cloneform.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }


  public savetransferForm() {

    this.cloneform.value.assetId = this.assetId;

    // Store previous state for change detection
    const previousState = this.previousAssetState || this.asset?.data || {};

    this.cloneform.value.fundingSource = this.transferform.value.fundingSource;

    this.cloneform.value.site = this.transferform.value.site;

    this.cloneform.value.building = this.transferform.value.building;

    this.cloneform.value.department = this.transferform.value.department;

    this.cloneform.value.room = this.transferform.value.room;

    let value = this.cloneform.value;
    this.coerceAssetPayloadForApi(value);

    if (this.transferform.valid) {

      this.auth.updateService("asset", value).then((data: any) => {

        let res = data;
        if (res.code == "0000") {
          // Automatically track custody changes for location transfer
          this.autoTrackCustodyChanges(previousState, value, 'TRANSFER');
          this.transferCloseModal();
        } else {
          this.transferform.reset();
          this.transferform.closeModal();
        }
      }).catch((err) => {
        console.log(err);
      });

    } else if (this.transferform != null) {
      Object.keys(this.transferform.controls).forEach(field => {
        const control = this.transferform.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }


  public saveassociateForm() {

    this.cloneform.value.assetId = this.assetId;

    this.cloneform.value.associate = this.associateform.value.associate;

    console.log("value-->", this.cloneform.value);
    this.coerceAssetPayloadForApi(this.cloneform.value);

    if (this.associateform.valid) {

      this.auth.updateService("asset", this.cloneform.value).then((data: any) => {

        let res = data;
        if (res.code == "0000") {
          this.associatecloseModal();
        } else {
          this.associateform.reset();
        }
      }).catch((err) => {
        console.log(err);
      });

    } else if (this.associateform != null) {
      Object.keys(this.associateform.controls).forEach(field => {
        const control = this.associateform.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }


  ImageURL: string = "/assets/images/avatar/avatar-1.png";
  private cloneImageObjectUrl: string | null = null;

  /** File input on asset detail card (inspection-style upload + persist). */
  onAssetDetailCardImageSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    if (!this.isAllowedAssetImageFile(file)) {
      this.notify.notify('error', `Use JPG, PNG, or WEBP (max ${Math.round(this.maxAssetImageBytes / (1024 * 1024))} MB).`);
      return;
    }
    this.uploadForm.get('file')?.setValue(file);
    this.onFileSubmit('assetImage');
  }

  onFileSelect(event: any, _allowedType: string, key: string) {
    if (!event?.target?.files?.length || key !== 'assetImage') return;
    const file = event.target.files[0] as File;
    if (!this.isAllowedAssetImageFile(file)) {
      this.notify.notify('error', `Use JPG, PNG, or WEBP (max ${Math.round(this.maxAssetImageBytes / (1024 * 1024))} MB).`);
      event.target.value = '';
      return;
    }
    this.uploadForm.get('file')?.setValue(file);
    this.onFileSubmit(key);
    event.target.value = '';
  }

  private isAllowedAssetImageFile(file: File): boolean {
    if (!file || file.size > this.maxAssetImageBytes) return false;
    const types = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp'];
    const name = (file.name || '').toLowerCase();
    if (types.includes(file.type)) return true;
    return /\.(jpe?g|png|webp)$/i.test(name);
  }

  /** Same URL resolution as asset-create (fileId or url). */
  private extractUploadedAssetImageRef(data: any): string | null {
    const uploaded = Array.isArray(data?.data) ? data.data : [];
    const payload = uploaded[0] ?? data?.data ?? data;
    if (!payload) return null;
    const fileIdRaw = payload?.fileId ?? payload?.fileid;
    const fileId =
      fileIdRaw != null && String(fileIdRaw).trim() !== '' ? String(fileIdRaw).trim() : null;
    const directUrl = payload?.url ?? payload?.fileUrl;
    if (directUrl != null && String(directUrl).trim() !== '') {
      return this.auth.resolveFileDownloadUrl(String(directUrl).trim());
    }
    if (fileId) return fileId;
    return null;
  }

  private isUploadApiSuccess(res: any): boolean {
    if (res == null) return false;
    const code = res?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (res?.success === true) return true;
    if (res?.error || res?.errors) return false;
    return Array.isArray(res?.data) ? res.data.length > 0 : !!res?.data;
  }

  imageMap: any = {};
  onFileSubmit(key: string) {
    if (key !== 'assetImage') return;
    const file = this.uploadForm?.get('file')?.value;
    if (!file || this.uploadForm == null) {
      if (this.uploadForm != null) {
        Object.keys(this.uploadForm.controls).forEach((field) => {
          const control = this.uploadForm.get(field);
          if (control instanceof FormControl) control.markAsTouched({ onlySelf: true });
        });
      }
      return;
    }
    const formData = new FormData();
    formData.append('file', file);
    this.assetImageUploading = true;
    this.auth.openSpinner();
    this.auth
      .UPLOAD('files/multi/upload', formData)
      .then((data: any) => {
        if (!this.isUploadApiSuccess(data)) {
          this.notify.notify('error', data?.message || 'Upload failed.');
          return;
        }
        const imageRef = this.extractUploadedAssetImageRef(data);
        if (!imageRef) {
          this.notify.notify('error', 'Upload did not return a file reference.');
          return;
        }
        this.imageMap[key] = imageRef;
        this.cloneform.patchValue({ assetImage: imageRef });
        void this.setCloneImagePreview(imageRef);
        return this.persistAssetImageAfterUpload(imageRef);
      })
      .catch(() => {
        this.notify.notify('error', 'Image upload failed.');
      })
      .finally(() => {
        this.auth.closeSpinner();
        this.assetImageUploading = false;
        this.uploadForm.get('file')?.setValue('');
      });
  }

  private persistAssetImageAfterUpload(imageUrl: string): Promise<void> {
    const payload = { ...this.cloneform.getRawValue() };
    payload.assetId = this.assetId;
    payload.assetImage = imageUrl;
    this.coerceAssetPayloadForApi(payload);
    return this.auth.updateService('asset', payload).then((res: any) => {
      if (res?.code != null && res.code !== '' && res.code !== '0000') {
        this.notify.notify('error', res?.message || 'Failed to save image.');
        return;
      }
      if (this.asset?.data) this.asset.data.assetImage = imageUrl;
      else if (this.asset) this.asset.assetImage = imageUrl;
      void this.setAssetImagePreview({
        ...(this.asset?.data ?? this.asset ?? {}),
        assetImage: imageUrl
      });
      this.notify.notify('success', 'Image saved.');
    }).catch(() => {
      this.notify.notify('error', 'Failed to save image.');
    });
  }

  Highcharts = Highcharts;
  // linechart: any = {
  //   series: [
  //     {
  //       showInLegend: false,
  //       name: 'Series',
  //       title: {
  //         text: ''
  //       },
  //       data: [
  //         43.1,
  //         95.6,
  //         148.5,
  //         216.4,
  //         194.1,
  //         95.6,
  //         54.4
  //       ],
  //       fillColor: {
  //         pattern: {
  //           color: "blue"
  //         }
  //       },
  //     }
  //   ],

  //   chart: {
  //     type: 'area',
  //   },

  //   title: {
  //     text: '',
  //   },

  //   xAxis: {
  //     title: {
  //       text: ""
  //     },
  //   },

  //   yAxis: {
  //     title: {
  //       text: ""
  //     },
  //   },

  // };


  // linechart = {
  //   series: this.deperations?.values,
  //   name: "Veteran",
  //   xAxis: {
  //     categories: this.deperations?.year,
  //     crosshair: true,
  //   },
  //   yAxis: {
  //     title: {
  //         text: "Veterans"
  //     }
  // },
  //   chart: {
  //     type: "column",
  //   },
  //   credits: {
  //     enabled: false,
  //   },
  //   title: {
  //     text: "",
  //   },
  // };





  openWarranty() {
    this.resetWarrantyForm();
    const mdW = document.getElementById("warrantyForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeWarranty() {
    const mdW = document.getElementById("warrantyForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.resetWarrantyForm();
  }

  private resetWarrantyForm(): void {
    this.warrantyForm.reset();
    this.warrantySelectedFiles = [];
    const input = document.getElementById('warrantyFiles') as HTMLInputElement | null;
    if (input) {
      input.value = '';
    }
  }

  onWarrantyFilesSelect(event: Event): void {
    const input = event.target as HTMLInputElement;
    const incoming = input.files?.length ? Array.from(input.files) : [];
    if (!incoming.length) {
      return;
    }
    const existing = new Set(
      this.warrantySelectedFiles.map((file) => `${file.name}-${file.size}-${file.lastModified}`)
    );
    incoming.forEach((file) => {
      const key = `${file.name}-${file.size}-${file.lastModified}`;
      if (!existing.has(key)) {
        this.warrantySelectedFiles.push(file);
        existing.add(key);
      }
    });
    input.value = '';
  }

  removeWarrantySelectedFile(index: number): void {
    this.warrantySelectedFiles = this.warrantySelectedFiles.filter((_, i) => i !== index);
  }

  openDonateForm() {
    const mdW = document.getElementById("donateAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeDonateForm() {
    const mdW = document.getElementById("donateAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.donateAssetForm.reset();
  }

  openBrokenForm() {
    const mdW = document.getElementById("brokenAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeBrokenForm() {
    const mdW = document.getElementById("brokenAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.brokenAssetForm.reset();
  }

  openDisposeForm() {
    const mdW = document.getElementById("disposeAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.eligibilityResult = null;
    this.selectedDisposalMethod = null;
  }

  closeDisposeForm() {
    const mdW = document.getElementById("disposeAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.disposeAssetForm.reset();
    this.eligibilityResult = null;
    this.selectedDisposalMethod = null;
  }

  /**
   * Load disposal methods for dropdown
   */
  async loadDisposalMethods(): Promise<void> {
    try {
      const response: any = await this.auth.queryService('disposalMethod', {});
      if (response && Array.isArray(response)) {
        this.disposalMethods = response.filter((m: any) => m.isActive);
      }
    } catch (error) {
      console.error('Error loading disposal methods:', error);
    }
  }

  /**
   * Load available auctions
   */
  async loadAuctions(): Promise<void> {
    try {
      const response: any = await this.auth.queryService('auction', {});
      if (response && Array.isArray(response)) {
        this.availableAuctions = response.filter((a: any) => a.status === 'SCHEDULED' || a.status === 'IN_PROGRESS');
      }
    } catch (error) {
      console.error('Error loading auctions:', error);
    }
  }

  /**
   * Load lots for selected auction
   */
  async loadAuctionLots(auctionId: string): Promise<void> {
    if (!auctionId) {
      this.availableLots = [];
      return;
    }
    try {
      const response: any = await this.auth.queryService(`auction/${auctionId}/lots`, {});
      if (response && response.code === '0000' && response.data) {
        this.availableLots = response.data.filter((lot: any) => lot.status === 'ACTIVE' || lot.status === 'PENDING');
      }
    } catch (error) {
      console.error('Error loading auction lots:', error);
      this.availableLots = [];
    }
  }

  /**
   * Check eligibility when disposal method is selected
   */
  async onDisposalMethodChange(): Promise<void> {
    const methodId = this.disposeAssetForm.get('disposalMethodId')?.value;
    if (!methodId || !this.assetId) {
      this.eligibilityResult = null;
      this.selectedDisposalMethod = null;
      return;
    }

    this.selectedDisposalMethod = this.disposalMethods.find(m => m.disposalMethodId === methodId);
    this.checkingEligibility = true;
    this.eligibilityResult = null;

    try {
      const result = await this.disposalEligibilityService.checkEligibility(this.assetId, methodId);
      this.eligibilityResult = result;
      
      if (!result.eligible) {
        this.notify.notify('warning', `Eligibility Check: ${result.reason}`);
      }
    } catch (error: any) {
      console.error('Error checking eligibility:', error);
      this.notify.notify('error', 'Error checking disposal eligibility');
    } finally {
      this.checkingEligibility = false;
    }
  }

  /**
   * Handle auction selection change
   */
  onAuctionChange(): void {
    const auctionId = this.disposeAssetForm.get('auctionId')?.value;
    this.loadAuctionLots(auctionId);
    this.disposeAssetForm.patchValue({ lotId: '' });
  }

  openRepairForm() {
    const mdW = document.getElementById("repairAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeRepairForm() {
    const mdW = document.getElementById("repairAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.repairAssetForm.reset();
  }

  openLostForm() {
    const mdW = document.getElementById("lostAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeLostForm() {
    const mdW = document.getElementById("lostAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.lostAssetForm.reset();
  }

  openSellForm() {
    const mdW = document.getElementById("sellAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeSellForm() {
    const mdW = document.getElementById("sellAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.sellAssetForm.reset();
  }

  submitDonateAsset(){
    let value = this.donateAssetForm.value;
    value.assetId = this.assetId;
    if(this.donateAssetForm.valid){
      console.log("value -> dona", value);
      this.auth
      .createService("donateAssets", value)
      .then((data: any) => {
        this.closeDonateForm();
      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
    }
  }

  submitBrokenAsset(){
    let value = this.brokenAssetForm.value;
    value.assetId = this.assetId;
    if(this.brokenAssetForm.valid){
      console.log("value -> warranty", value);
      this.auth
        .createService("brokenAssets", value)
        .then((data: any) => {
          this.closeBrokenForm();
         })
        .catch((err) => {
          this.auth.closeSpinner();
          console.log(err);
        });
    }
  }

  async submitDisposeAsset() {
    if (!this.disposeAssetForm.valid) {
      Object.keys(this.disposeAssetForm.controls).forEach(field => {
        const control = this.disposeAssetForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }

    // Check eligibility if not already checked or if method changed
    const methodId = this.disposeAssetForm.get('disposalMethodId')?.value;
    if (methodId && this.assetId) {
      if (!this.eligibilityResult) {
        await this.onDisposalMethodChange();
      }
      
      if (this.eligibilityResult && !this.eligibilityResult.eligible) {
        this.notify.notify('error', `Cannot proceed: ${this.eligibilityResult.reason}`);
        return;
      }
    }

    const formValue = this.disposeAssetForm.value;
    const disposalRecord: DisposalRecord = {
      assetId: this.assetId,
      disposalMethodId: formValue.disposalMethodId,
      disposalDate: formValue.disposalDate,
      disposalStatus: 'PENDING',
      disposedTo: formValue.disposedTo || undefined,
      estimatedValue: formValue.estimatedValue ? parseFloat(formValue.estimatedValue) : undefined,
      recoveredValue: formValue.recoveredValue ? parseFloat(formValue.recoveredValue) : undefined,
      notes: formValue.notes || undefined,
      // Auction-specific
      auctionId: formValue.auctionId || undefined,
      lotId: formValue.lotId || undefined,
      // Transfer-specific
      transferTo: formValue.transferTo || undefined,
      transferReason: formValue.transferReason || undefined,
      // Destruction-specific
      destructionMethod: formValue.destructionMethod || undefined,
      destructionWitness: formValue.destructionWitness || undefined,
    };

    try {
      const created = await this.disposalRecordService.createDisposalRecord(disposalRecord);
      this.notify.notify('success', 'Disposal record created successfully');
      this.closeDisposeForm();
      // Refresh asset data to show updated status
      this.query(this.assetId);
    } catch (error: any) {
      console.error('Error creating disposal record:', error);
      this.notify.notify('error', error?.message || 'Error creating disposal record');
    }
  }

  submitRepairAsset(){
    let value = this.repairAssetForm.value;
    value.assetId = this.assetId;
    if(this.repairAssetForm.valid){

      console.log("value -> warranty", value);
      this.auth
      .createService("repairAssets", value)
      .then((data: any) => {
        this.closeRepairForm();
      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
    }
  }

  submitLostAsset(){
    let value = this.lostAssetForm.value;
    value.assetId = this.assetId;
    if(this.lostAssetForm.valid){
      console.log("value -> warranty", value);
      this.auth
      .createService("lostAssets", value)
      .then((data: any) => {
        this.closeLostForm();
      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
    }
  }

  submitSellAsset(){
    let value = this.sellAssetForm.value;
    value.assetId = this.assetId;
    console.log("value -> warranty", value);
    this.auth
      .createService("sellAssets", value)
      .then((data: any) => {
        this.closeSellForm();
       })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
  }

  // query warranty
  warrantyData: any[] = [];
  queryWarranty(): void {
    if (!this.assetId) {
      this.warrantyData = [];
      return;
    }
    this.auth
      .queryService(`warranty/asset/${this.assetId}`)
      .then((data: any) => {
        this.warrantyData = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      })
      .catch((err) => {
        console.log(err);
        this.warrantyData = [];
      });
  }

  private formatWarrantyExpiryDate(value: any): string {
    if (!value) {
      return '';
    }
    const d = value instanceof Date ? value : new Date(value);
    if (isNaN(d.getTime())) {
      return '';
    }
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}T00:00:00`;
  }

  getWarrantyAttachmentLabel(wd: any): string {
    const attachments = Array.isArray(wd?.attachments) ? wd.attachments : [];
    if (!attachments.length) {
      return '—';
    }
    if (attachments.length === 1) {
      return attachments[0]?.fileName || '—';
    }
    return `+${attachments.length} file`;
  }

  submitWarranty() {
    if (!this.assetId) {
      this.notify.notify('error', 'Asset ID is missing.');
      return;
    }
    if (this.warrantyForm.invalid) {
      Object.keys(this.warrantyForm.controls).forEach((field) => {
        const control = this.warrantyForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }

    const value = this.warrantyForm.value;
    const formData = new FormData();
    formData.append('warrantyName', value.warrantyName ?? '');
    if (value.warrantyNumber) {
      formData.append('warrantyNumber', value.warrantyNumber);
    }
    formData.append('expiryDate', this.formatWarrantyExpiryDate(value.expiryDate));
    formData.append('assetId', this.assetId);
    if (value.notes) {
      formData.append('notes', value.notes);
    }
    formData.append('renewalReminderDays', value.renewalReminderDays ?? '');
    this.warrantySelectedFiles.forEach((file) => formData.append('file', file));

    this.auth.openSpinner();
    this.auth.uploadWarranty(formData).then((data: any) => {
      this.auth.closeSpinner();
      if (data?.code != null && data.code !== '' && data.code !== '0000') {
        this.notify.notify('error', data?.message || 'Unable to create warranty.');
        return;
      }
      this.closeWarranty();
      this.queryWarranty();
      this. queryNotification();
      this.notify.notify('success', data?.message || 'Warranty created successfully');
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || 'Error creating warranty');
      console.log(err);
    });
  }

  
  downloadWarrantyAttachment(att: any, event?: Event): void {
    event?.stopPropagation();
    const fileRef = att?.fileUrl || att?.fileId || '';
    const sourceUrl = this.auth.resolveFileDownloadUrl(fileRef);
    if (!sourceUrl) {
      return;
    }
    const fileName = String(att?.fileName ?? '').trim() || 'attachment';
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download attachment.');
        return;
      }
      const anchor = document.createElement('a');
      anchor.href = blobUrl;
      anchor.download = fileName;
      anchor.rel = 'noopener';
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  deleteWarrantyAttachment(fileId: string): void {
    if (!fileId) {
      return;
    }
    this.auth.openSpinner();
    this.auth.deleteWarrantyDocument(fileId).then((data: any) => {
      this.auth.closeSpinner();
      if (data?.code != null && data.code !== '' && data.code !== '0000') {
        this.notify.notify('error', data?.message || 'Unable to delete attachment.');
        return;
      }
      this.queryWarranty();
      this. queryNotification();
      this.notify.notify('success', data?.message || 'Attachment deleted successfully');
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || 'Error deleting attachment');
      console.log(err);
    });
  }

  getWarrantyAttachmentKey(att: any): string {
    return String(att?.fileId ?? att?.fileUrl ?? att?.fileName ?? '');
  }

  getWarrantyAttachmentMediaType(att: any): 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | null {
    return this.getAssetDocumentMediaType(this.normalizeAssetDocument(att));
  }

  isWarrantyAttachmentPreviewable(att: any): boolean {
    return this.getWarrantyAttachmentMediaType(att) != null;
  }

  isWarrantyAttachmentPreviewLoading(att: any): boolean {
    const key = this.getWarrantyAttachmentKey(att);
    return !!this.warrantyAttachmentPreviews[key]?.loading;
  }

  getWarrantyAttachmentPreviewUrl(att: any): string {
    const key = this.getWarrantyAttachmentKey(att);
    return this.warrantyAttachmentPreviews[key]?.previewUrl || '';
  }

  private releaseWarrantyAttachmentPreviews(): void {
    this.warrantyAttachmentPreviewObjectUrls.forEach((url) => URL.revokeObjectURL(url));
    this.warrantyAttachmentPreviewObjectUrls = [];
    this.warrantyAttachmentPreviews = {};
  }

  private async loadWarrantyAttachmentPreviews(wd: any): Promise<void> {
    const attachments = Array.isArray(wd?.attachments) ? wd.attachments : [];
    for (const att of attachments) {
      const key = this.getWarrantyAttachmentKey(att);
      const normalized = this.normalizeAssetDocument(att);
      const mediaType = this.getAssetDocumentMediaType(normalized);
      const needsBlobPreview = mediaType === 'PHOTO' || mediaType === 'VIDEO' || mediaType === 'AUDIO';
      this.warrantyAttachmentPreviews[key] = { previewUrl: '', loading: needsBlobPreview };

      if (!needsBlobPreview) {
        this.warrantyAttachmentPreviews[key] = { previewUrl: '', loading: false };
        continue;
      }

      const sourceUrl = normalized.downloadUrl;
      if (!sourceUrl) {
        this.warrantyAttachmentPreviews[key] = { previewUrl: '', loading: false };
        continue;
      }

      if (/^(blob:|data:)/i.test(sourceUrl)) {
        this.warrantyAttachmentPreviews[key] = { previewUrl: sourceUrl, loading: false };
        this.cdr.markForCheck();
        continue;
      }

      if (this.isDirectDisplayMediaUrl(sourceUrl)) {
        this.warrantyAttachmentPreviews[key] = {
          previewUrl: this.normalizeMediaDisplayUrl(sourceUrl),
          loading: false
        };
        this.cdr.markForCheck();
        continue;
      }

      try {
        const blobUrl = await this.auth.getMediaBlobUrl(sourceUrl);
        if (blobUrl) {
          this.warrantyAttachmentPreviewObjectUrls.push(blobUrl);
          this.warrantyAttachmentPreviews[key] = { previewUrl: blobUrl, loading: false };
        } else {
          this.warrantyAttachmentPreviews[key] = { previewUrl: '', loading: false };
        }
      } catch {
        this.warrantyAttachmentPreviews[key] = { previewUrl: '', loading: false };
      }
      this.cdr.markForCheck();
    }
  }

  getWarrantyAudioPlayableSrc(att: any): string {
    const previewUrl = this.getWarrantyAttachmentPreviewUrl(att);
    if (previewUrl) {
      return previewUrl;
    }
    const normalized = this.normalizeAssetDocument(att);
    const sourceUrl = String(normalized.downloadUrl ?? '').trim();
    if (/^(blob:|data:)/i.test(sourceUrl)) {
      return sourceUrl;
    }
    if (this.isDirectDisplayMediaUrl(sourceUrl)) {
      return this.normalizeMediaDisplayUrl(sourceUrl);
    }
    return '';
  }

  openWarrantyAttachmentFullPreview(att: any): void {
    const normalized = this.normalizeAssetDocument(att);
    const type = this.getAssetDocumentMediaType(normalized);
    if (!type) {
      this.notify.notify('warning', 'Preview is not available for this file type.');
      return;
    }
    this.viewDocumentRow = normalized;

    if (type === 'PDF') {
      const sourceUrl = normalized.downloadUrl || this.auth.resolveFileDownloadUrl(att?.fileUrl || att?.fileId || '');
      void this.openAssetDocumentPdfPreview(sourceUrl);
      return;
    }

    const previewUrl = type === 'AUDIO'
      ? this.getWarrantyAudioPlayableSrc(att)
      : this.getWarrantyAttachmentPreviewUrl(att);

    if ((type === 'VIDEO' || type === 'AUDIO') && !previewUrl) {
      this.notify.notify('warning', `${type === 'VIDEO' ? 'Video' : 'Audio'} is still loading.`);
      return;
    }

    if (!previewUrl) {
      this.notify.notify('warning', 'Preview is still loading.');
      return;
    }

    this.documentMediaPreviewType = type;
    this.documentMediaPreviewUrl = previewUrl;
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = false;
    this.documentMediaPreviewOpen = true;
    document.body.classList.add(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();
  }

  openWarrantyView(wd: any, content: TemplateRef<any>): void {
    if (!wd) {
      return;
    }
    this.viewWarrantyRow = wd;
    this.releaseWarrantyAttachmentPreviews();
    void this.loadWarrantyAttachmentPreviews(wd);
    const modalRef = this.modalService.open(content, { size: 'lg', backdrop: 'static' });
    modalRef.result.finally(() => {
      this.closeAssetDocumentMediaPreview();
      this.releaseWarrantyAttachmentPreviews();
      this.viewWarrantyRow = null;
    });
  }

  closeWarrantyView(modal: any): void {
    this.closeAssetDocumentMediaPreview();
    modal.dismiss();
  }

  deleteWarranty(wd: any): void {
    const warrantyId = wd?.warrantyId;
    if (!warrantyId) {
      return;
    }
    this.auth.openSpinner();
    this.auth.deleteWarranty(warrantyId).then((data: any) => {
      this.auth.closeSpinner();
      if (data?.code != null && data.code !== '' && data.code !== '0000') {
        this.notify.notify('error', data?.message || 'Unable to delete warranty.');
        return;
      }
      this.queryWarranty();
      this.notify.notify('success', data?.message || 'Warranty deleted successfully');
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || 'Error deleting warranty');
      console.log(err);
    });
  }

  openInsurance() {
    const mdW = document.getElementById('insuranceForm');
    this.insuranceForm.reset({ insurance: null });
    const source = this.assetDetails?.availableInsurance;
    this.linkInsuranceDropdownOptions = this.insuranceRowsForLinkDropdown(source);
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  /** insuranceId values already linked to this asset (as shown in the Insurance tab table). */
  private linkedInsuranceIds(): Set<string> {
    const out = new Set<string>();
    for (const row of this.insuranceData ?? []) {
      const id = row?.insuranceId;
      if (id != null && String(id).trim() !== '') {
        out.add(String(id));
      }
    }
    return out;
  }

  /** Drop rows whose insuranceId is already linked on this asset. */
  private insuranceRowsForLinkDropdown(source: any[] | null | undefined): any[] {
    const rows = Array.isArray(source) ? source : [];
    const linked = this.linkedInsuranceIds();
    return rows.filter((r: any) => {
      const id = r?.insuranceId;
      if (id == null || String(id).trim() === '') {
        return false;
      }
      return !linked.has(String(id));
    });
  }

  closeInsurance() {
    const mdW = document.getElementById("insuranceForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.insuranceForm.reset();
  }

  submitInsurance() {
    let insuranceId = this.insuranceForm.get('insurance')?.value;

    this.auth
    .createService(`insuranceMapping/${this.assetId}/${insuranceId}`,{})
    .then((data: any) => {
      console.log("RESPONSE" , data);
      if (data.code === '0000') {
        return this.queryAll();
      }
      this. queryNotification();
      return Promise.resolve();
    })
    .then(() => {
      this.closeInsurance();
      this. queryNotification();
      this.auth.closeSpinner();
    })
    .catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }


  openContract() {
    const mdW = document.getElementById("contractForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  openSpare() {
    const mdW = document.getElementById("spareForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeContract() {
    const mdW = document.getElementById("contractForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.contractForm.reset();
  }

  closeSpare() {
    const mdW = document.getElementById("spareForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.spareForm.reset();
  }

  submitContract() {
    let contractId = this.contractForm.get('contract')?.value;

    this.auth
    .createService(`contractMapping/${this.assetId}/${contractId}`, {})
    .then((data: any) => {
      console.log("C_RESPONSE" , data);
      if(data.code === '0000'){
        this.contractForm.reset();
        this.notify.notify('success', data?.message || 'Contract linked successfully');
        this.queryAll();
        this. queryNotification();
      }
      else {
        this.notify.notify('error', data?.message || 'Already Exists!');
      }
      this.closeContract();
      // this.query();
      this.auth.closeSpinner();
    })
    .catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || err?.message || 'Error linking contract');
      console.log(err);
    });
  }

  // submitSpare() {
  //   let spareId = this.spareForm.get('spare')?.value;
  //   let partQuantity = this.spareForm.get('partQuantity')?.value;
  //   this.auth
  //   .createService(`spareMapping/${this.assetId}/${spareId}`,{ 
  //     partQuantity: partQuantity
  //   })
  //   .then((data: any) => {
  //     console.log("SPARE_RESPONSE" , data);
  //     if(data.code === '0000'){
  //       this.querySpareData();
  //       // this.queryAll();
  //     }
  //     this.closeSpare();
  //     // this.query();
  //     this.auth.closeSpinner();
  //   })
  //   .catch((err) => {
  //     this.auth.closeSpinner();
  //     console.log(err);
  //   });
  // }

submitSpare() {
  if (this.spareForm.invalid) {
    Object.keys(this.spareForm.controls).forEach(field => {
      const control = this.spareForm.get(field);
      if (control instanceof FormControl) {
        control.markAsTouched({ onlySelf: true });
      }
    });
    return;
  }

  let spareId = this.spareForm.get('spare')?.value;
  let partQuantity = this.spareForm.get('partQuantity')?.value;

  console.log("Sending partQuantity:", partQuantity); 

  this.auth
    .createService(`spareMapping/${this.assetId}/${spareId}`, {
      partQuantity: partQuantity 
    })
    .then((data: any) => {
      if (data.code === '0000') {
        this.querySpareData();
      }
      this.closeSpare();
      this.auth.closeSpinner();
    })
    .catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
}

private setupSpareFormValidation(): void {
  const spareControl = this.spareForm.get('spare');
  const quantityControl = this.spareForm.get('partQuantity');
  if (!spareControl || !quantityControl) {
    return;
  }

  spareControl.valueChanges.subscribe((spareId: any) => {
    this.selectedSpare = spareId;
    if (!spareId) {
      quantityControl.reset();
      quantityControl.disable();
      return;
    }

    const availableQuantity = this.getAvailableSpares(spareId);
    quantityControl.enable();
    quantityControl.setValidators([
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^[0-9]+$/),
      this.maxAvailableQuantityValidator(availableQuantity)
    ]);
    quantityControl.updateValueAndValidity();
  });
}

private maxAvailableQuantityValidator(maxQuantity: number | null | undefined) {
  return (control: AbstractControl): ValidationErrors | null => {
    if (control.value === null || control.value === undefined || control.value === '') {
      return null;
    }

    const quantity = Number(control.value);
    if (Number.isNaN(quantity)) {
      return null;
    }

    if (maxQuantity === null || maxQuantity === undefined) {
      return null;
    }

    if (quantity > Number(maxQuantity)) {
      return { exceedsAvailable: { max: Number(maxQuantity), actual: quantity } };
    }

    return null;
  };
}
  get documentRows(): FormArray {
    return this.documentsForm.get('rows') as FormArray;
  }

  createDocumentRow(): FormGroup {
    return this.fb.group({
      description: ['', Validators.maxLength(this.documentDescriptionMaxLength)],
      file: [null, Validators.required]
    });
  }

  addDocumentRow(): void {
    this.documentRows.push(this.createDocumentRow());
  }

  removeDocumentRow(index: number): void {
    if (this.documentRows.length <= 1) {
      return;
    }
    this.documentRows.removeAt(index);
  }

  onDocumentFileSelect(event: Event, index: number): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.documentRows.at(index).get('file')?.setValue(file);
  }

  queryAssetDocuments(): void {
    if (!this.assetId) {
      return;
    }
    this.auth.queryService(`assetDocuments/${this.assetId}`).then((data: any) => {
      const rows = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      this.assetDocuments = rows.map((doc: any) => this.normalizeAssetDocument(doc));
    }).catch((err) => {
      console.log(err);
      this.assetDocuments = [];
    });
  }

  private normalizeAssetDocument(doc: any): any {
    const fileRef = doc?.fileUrl || doc?.url || doc?.fileId || '';
    return {
      ...doc,
      downloadUrl: this.auth.resolveFileDownloadUrl(fileRef)
    };
  }

  isAssetDocumentImage(doc: any): boolean {
    return this.getAssetDocumentMediaType(doc) === 'PHOTO';
  }

  getAssetDocumentMediaType(doc: any): 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | null {
    const type = String(doc?.fileType ?? '').toLowerCase();
    const name = String(doc?.fileName ?? '').toLowerCase();
    if (type.startsWith('image/')) {
      return 'PHOTO';
    }
    if (type.startsWith('video/')) {
      return 'VIDEO';
    }
    if (type.startsWith('audio/')) {
      return 'AUDIO';
    }
    if (type === 'application/pdf' || name.endsWith('.pdf')) {
      return 'PDF';
    }
    const imageExts = ['.jpg', '.jpeg', '.png', '.gif', '.webp', '.bmp', '.svg'];
    const videoExts = ['.mp4', '.webm', '.mov', '.avi', '.mkv', '.m4v'];
    const audioExts = ['.mp3', '.wav', '.ogg', '.oga', '.m4a', '.aac', '.flac', '.opus', '.webm'];
    if (imageExts.some((ext) => name.endsWith(ext))) {
      return 'PHOTO';
    }
    if (videoExts.some((ext) => name.endsWith(ext))) {
      return 'VIDEO';
    }
    if (audioExts.some((ext) => name.endsWith(ext))) {
      return 'AUDIO';
    }
    return null;
  }

  getAssetDocumentFileIcon(doc: any): string {
    const name = String(doc?.fileName ?? '').toLowerCase();
    if (name.endsWith('.pdf')) {
      return 'fa fa-file-pdf-o';
    }
    if (name.endsWith('.doc') || name.endsWith('.docx')) {
      return 'fa fa-file-word-o';
    }
    if (name.endsWith('.xls') || name.endsWith('.xlsx')) {
      return 'fa fa-file-excel-o';
    }
    if (name.endsWith('.ppt') || name.endsWith('.pptx')) {
      return 'fa fa-file-powerpoint-o';
    }
    if (name.endsWith('.zip') || name.endsWith('.rar') || name.endsWith('.7z')) {
      return 'fa fa-file-archive-o';
    }
    if (name.endsWith('.mp4') || name.endsWith('.webm') || name.endsWith('.mov') || name.endsWith('.avi') || name.endsWith('.mkv')) {
      return 'fa fa-file-video-o';
    }
    if (name.endsWith('.mp3') || name.endsWith('.wav') || name.endsWith('.ogg') || name.endsWith('.m4a')) {
      return 'fa fa-file-audio-o';
    }
    if (/\.(jpg|jpeg|png|gif|webp|bmp|svg)$/.test(name)) {
      return 'fa fa-file-image-o';
    }
    return 'fa fa-file-o';
  }

  isAssetDocumentPreviewable(doc: any): boolean {
    return this.getAssetDocumentMediaType(doc) != null;
  }

  formatDocumentFileSize(bytes: number | null | undefined): string {
    if (bytes == null || Number.isNaN(Number(bytes))) {
      return '—';
    }
    const size = Number(bytes);
    if (size < 1024) {
      return `${size} B`;
    }
    if (size < 1024 * 1024) {
      return `${(size / 1024).toFixed(1)} KB`;
    }
    return `${(size / (1024 * 1024)).toFixed(1)} MB`;
  }

  openAssetDocumentView(doc: any, content: TemplateRef<any>): void {
    if (!doc) {
      return;
    }
    this.viewDocumentRow = this.normalizeAssetDocument(doc);
    this.viewDocumentPreviewUrl = '';
    this.viewDocumentPreviewSourceUrl = '';
    this.viewDocumentPreviewLoading = this.isAssetDocumentPreviewable(this.viewDocumentRow);
    const modalRef = this.modalService.open(content, { size: 'lg', backdrop: 'static' });
    modalRef.result.finally(() => {
      this.closeAssetDocumentMediaPreview();
      this.releaseViewDocumentPreviewUrl();
      this.viewDocumentRow = null;
      this.viewDocumentPreviewLoading = false;
      this.viewDocumentPreviewSourceUrl = '';
    });
    if (this.isAssetDocumentPreviewable(this.viewDocumentRow)) {
      void this.loadAssetDocumentPreview(this.viewDocumentRow);
    }
  }

  closeAssetDocumentView(modal: any): void {
    this.closeAssetDocumentMediaPreview();
    modal.dismiss();
  }

  openAssetDocumentFullPreview(): void {
    if (!this.viewDocumentRow) {
      return;
    }
    const type = this.getAssetDocumentMediaType(this.viewDocumentRow);
    if (!type) {
      this.notify.notify('warning', 'Preview is not available for this file type.');
      return;
    }
    if (type === 'PDF') {
      const sourceUrl = this.getAssetDocumentPreviewUrl(this.viewDocumentRow);
      if (!sourceUrl) {
        this.notify.notify('warning', 'Preview is not ready yet.');
        return;
      }
      void this.openAssetDocumentPdfPreview(sourceUrl);
      return;
    }
    if (!this.viewDocumentPreviewUrl) {
      this.notify.notify('warning', 'Preview is still loading.');
      return;
    }
    this.documentMediaPreviewType = type;
    this.documentMediaPreviewUrl = this.viewDocumentPreviewUrl;
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = false;
    this.documentMediaPreviewOpen = true;
    document.body.classList.add(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();
  }

  closeAssetDocumentMediaPreview(): void {
    this.documentMediaPreviewOpen = false;
    this.documentMediaPreviewType = null;
    this.documentMediaPreviewUrl = '';
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = false;
    document.body.classList.remove(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();
  }

  private getAssetDocumentPreviewUrl(doc: any): string {
    const fileUrl = String(doc?.fileUrl ?? '').trim();
    const fileId = String(doc?.fileId ?? '').trim();
    if (fileUrl) {
      return this.normalizeAssetDocument({ fileUrl, fileId }).downloadUrl;
    }
    if (fileId) {
      return this.auth.resolveFileDownloadUrl(fileId);
    }
    return doc?.downloadUrl || this.viewDocumentPreviewSourceUrl || '';
  }

  private async openAssetDocumentPdfPreview(raw: string): Promise<void> {
    this.documentMediaPreviewOpen = true;
    this.documentMediaPreviewType = 'PDF';
    this.documentMediaPreviewUrl = '';
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = true;
    document.body.classList.add(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();

    if (/^(blob:|data:)/i.test(raw)) {
      this.documentMediaPreviewPdfSrc = raw;
      this.documentMediaPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }
    if (this.isDirectDisplayMediaUrl(raw)) {
      this.documentMediaPreviewPdfIframeUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.normalizeMediaDisplayUrl(raw));
      this.documentMediaPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }

    const cached = this.pdfPreviewDataCache[raw];
    if (cached) {
      this.documentMediaPreviewPdfSrc = cached;
      this.documentMediaPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }

    const data = await this.fetchPdfAsUint8Array(raw);
    if (!data) {
      this.closeAssetDocumentMediaPreview();
      this.notify.notify('error', 'Unable to load PDF preview.');
      this.cdr.markForCheck();
      return;
    }
    this.pdfPreviewDataCache[raw] = data;
    this.documentMediaPreviewPdfSrc = data;
    this.documentMediaPreviewLoading = false;
    this.cdr.markForCheck();
  }

  private async fetchPdfAsUint8Array(serverUrl: string): Promise<Uint8Array | null> {
    const u = (serverUrl || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || this.isDirectDisplayMediaUrl(u)) {
      return null;
    }
    const normalized = this.auth.resolveFileDownloadUrl(u);
    if (!normalized) {
      return null;
    }
    const token = localStorage.getItem('asatrax_token') ?? '';
    try {
      const resp = await fetch(normalized, {
        headers: { channel: 'WEB', Authorization: `Bearer ${token}` }
      });
      if (!resp.ok) {
        return null;
      }
      const buf = await resp.arrayBuffer();
      return buf.byteLength ? new Uint8Array(buf) : null;
    } catch {
      return null;
    }
  }

  private isDirectDisplayMediaUrl(url: string): boolean {
    const u = (url || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || !/^https?:\/\//i.test(u)) {
      return false;
    }
    if (u.includes('/uploads/')) {
      return true;
    }
    const filesDownloadPrefix = `${this.auth.BASE_URL}/files/download/`;
    const legacyDownloadPrefix = `${this.auth.BASE_URL}/download/`;
    if (u.startsWith(filesDownloadPrefix) || u.startsWith(legacyDownloadPrefix)) {
      return false;
    }
    if (/^\/?download\//i.test(u)) {
      return false;
    }
    try {
      const parsed = new URL(u);
      const apiBase = new URL(this.auth.BASE_URL);
      return parsed.origin !== apiBase.origin;
    } catch {
      return false;
    }
  }

  private normalizeMediaDisplayUrl(url: string): string {
    const u = (url || '').trim();
    if (!u) {
      return '';
    }
    try {
      const parsed = new URL(u);
      parsed.pathname = parsed.pathname
        .split('/')
        .map((segment) => {
          if (!segment) {
            return segment;
          }
          try {
            return encodeURIComponent(decodeURIComponent(segment));
          } catch {
            return encodeURIComponent(segment);
          }
        })
        .join('/');
      return parsed.toString();
    } catch {
      return encodeURI(u);
    }
  }

  private async loadAssetDocumentPreview(doc: any): Promise<void> {
    this.releaseViewDocumentPreviewUrl();
    this.viewDocumentPreviewLoading = true;
    const sourceUrl = doc?.downloadUrl || this.auth.resolveFileDownloadUrl(doc?.fileUrl || doc?.fileId || '');
    this.viewDocumentPreviewSourceUrl = sourceUrl;
    const mediaType = this.getAssetDocumentMediaType(doc);
    if (mediaType === 'PDF') {
      this.viewDocumentPreviewLoading = false;
      return;
    }
    try {
      const blobUrl = await this.auth.getMediaBlobUrl(sourceUrl);
      if (blobUrl) {
        this.viewDocumentPreviewObjectUrl = blobUrl;
        this.viewDocumentPreviewUrl = blobUrl;
      }
    } catch {
      this.notify.notify('error', 'Unable to load preview.');
    } finally {
      this.viewDocumentPreviewLoading = false;
    }
  }

  private releaseViewDocumentPreviewUrl(): void {
    if (this.viewDocumentPreviewObjectUrl) {
      URL.revokeObjectURL(this.viewDocumentPreviewObjectUrl);
      this.viewDocumentPreviewObjectUrl = null;
    }
    this.viewDocumentPreviewUrl = '';
  }

  downloadAssetDocument(doc: any, event?: Event): void {
    event?.stopPropagation();
    const normalized = this.normalizeAssetDocument(doc);
    const sourceUrl = normalized.downloadUrl;
    if (!sourceUrl) {
      return;
    }
    const fileName = String(doc?.fileName ?? '').trim() || 'document';
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download document.');
        return;
      }
      const anchor = document.createElement('a');
      anchor.href = blobUrl;
      anchor.download = fileName;
      anchor.rel = 'noopener';
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download document.'));
  }

  openDocument() {
    this.resetDocumentsForm();
    const mdW = document.getElementById("documentForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeDocument() {
    const mdW = document.getElementById("documentForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.resetDocumentsForm();
  }

  private resetDocumentsForm(): void {
    this.documentsForm.setControl('rows', this.fb.array([this.createDocumentRow()]));
  }

  submitDocument() {
    if (!this.assetId) {
      this.notify.notify('error', 'Asset ID is missing.');
      return;
    }

    let hasFile = true;
    this.documentRows.controls.forEach((row) => {
      const fileControl = row.get('file');
      if (!fileControl?.value) {
        hasFile = false;
        fileControl?.markAsTouched({ onlySelf: true });
      }
    });

    if (!hasFile) {
      this.notify.notify('error', 'Please select a file for each row.');
      return;
    }

    const formData = new FormData();
    this.documentRows.controls.forEach((row) => {
      formData.append('file', row.get('file')?.value);
      formData.append('description', row.get('description')?.value ?? '');
    });

    this.auth.openSpinner();
    this.auth.uploadAssetDocuments(this.assetId, formData).then((data: any) => {
      this.auth.closeSpinner();
      this.closeDocument();
      this.queryAssetDocuments();
      this.notify.notify('success', 'Document(s) uploaded successfully');
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || 'Error uploading document(s)');
      console.log(err);
    });
  }

  deleteAssetDocument(fileId: string): void {
    if (!fileId) {
      return;
    }
    this.auth.openSpinner();
    this.auth.deleteAssetDocument(fileId).then(() => {
      this.auth.closeSpinner();
      this.queryAssetDocuments();
      this.notify.notify('success', 'Document deleted successfully');
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || 'Error deleting document');
      console.log(err);
    });
  }

  openLinkAsset() {
    const mdW = document.getElementById("linkAssetForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeLinkAsset() {
    const mdW = document.getElementById("linkAssetForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.linkAssetForm.reset();
  }

  get availableLinkAssets(): any[] {
    const all = this.assetDetails?.assets;
    if (!Array.isArray(all)) {
      return [];
    }
    const linkedIds = new Set((this.linkedAssetData || []).map((a: any) => a.assetId));
    return all.filter((a: any) => {
      const id = a?.assetId ?? a?.asseetId;
      return id && id !== this.assetId && !linkedIds.has(id);
    });
  }

  public queryLinkedAssets(): void {
    if (!this.assetId) {
      this.linkedAssetData = [];
      return;
    }
    this.auth.queryService(`asset/link/${this.assetId}`).then((data: any) => {
      const rows = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      this.linkedAssetData = rows;
    }).catch((err) => {
      console.log(err);
      this.linkedAssetData = [];
    });
  }

  submitLinkAsset(): void {
    if (!this.linkAssetForm.valid) {
      this.notify.notify('error', 'Please select an asset to link');
      return;
    }
    const linkedAssetId = this.linkAssetForm.value.linkedAssetId;
    this.auth.openSpinner();
    this.auth.createService('asset/link', {
      assetId: this.assetId,
      linkedAssetId
    }).then((data: any) => {
      this.auth.closeSpinner();
      if (data?.code === '0000') {
        this.closeLinkAsset();
        this.queryLinkedAssets();
        this.notify.notify('success', data.message || 'Assets linked successfully');
      } else {
        this.notify.notify('error', data?.message || 'Error linking asset');
      }
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', err?.error?.message || 'Error linking asset');
      console.log(err);
    });
  }

  unlinkLinkedAsset(linkedAssetId: string, content: TemplateRef<any>): void {
    this.openUnlinkConfirmModal('asset', linkedAssetId, content);
  }

  viewLinkedAsset(assetId: string): void {
    this.router.navigate([`/${this.lang.getLanguage()}/home/asset-detail/${assetId}`]);
  }



  // asset history by assetId
  assetHistoryData: any = [];
  public queryAssetHistoryByAstId(id: any): void {
    this.auth.queryService("assetHistory/" + id).then((data: any) => {
      this.assetHistoryData = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
    }).catch((err) => {
      console.log(err);
      this.assetHistoryData = [];
    });
  }

  displayHistoryValue(value: any): string {
    if (value == null || value === '' || value === 'null') {
      return '—';
    }
    return value;
  }

  // asset audit by assetId
  assetAuditData: any;
  public queryAssetAuditByAstId(id: any): void {
    this.auth.queryService("auditList/" + id).then((data: any) => {
      this.assetAuditData = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  // query insurance
  insuranceData: any;
  public queryInsurance(): void {
    this.auth
      .queryService('insurances', {})
      .then((data: any) => {
        this.insuranceData = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }

  // query contract
  contractData: any;
  public queryContract(): void {
    this.auth.queryService("contracts", {}).then((data: any) => {
      this.contractData = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  // Case-related methods
  public queryCaseData(): void {
    this.auth.queryService(`caseAssetMapping/asset/${this.assetId}`).then((data: any) => {
      this.caseData = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  public queryAvailableCases(): void {
    this.auth.queryService("cases", {}).then((data: any) => {
      this.availableCases = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  openCaseLinkForm(): void {
    const mdW = document.getElementById("caseLinkForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
  }

  closeCaseLinkForm(): void {
    const mdW = document.getElementById("caseLinkForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.caseLinkForm.reset();
  }

  submitCaseLink(): void {
    if (this.caseLinkForm.valid) {
      this.auth.openSpinner();
      const formData = {
        caseId: this.caseLinkForm.value.caseId,
        assetId: this.assetId,
        linkReason: this.caseLinkForm.value.linkReason,
        status: this.caseLinkForm.value.status || 'ACTIVE'
      };
      this.auth.createService("caseAssetMapping", formData).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.closeCaseLinkForm();
          this.queryCaseData();
          this.queryAll();
          this.notify.notify('success', 'Case linked successfully');
        } else {
          this.notify.notify('error', data.message || 'Error linking case');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error linking case');
        console.log(err);
      });
    }
  }

  unlinkCase(mappingId: string, content: TemplateRef<any>): void {
    this.openUnlinkConfirmModal('case', mappingId, content);
  }

  unlinkInsurance(insuranceId: string, content: TemplateRef<any>): void {
    this.openUnlinkConfirmModal('insurance', insuranceId, content);
  }

  unlinkContract(contractId: string, content: TemplateRef<any>): void {
    this.openUnlinkConfirmModal('contract', contractId, content);
  }

  openUnlinkConfirmModal(
    kind: 'insurance' | 'case' | 'contract' | 'asset',
    id: string,
    content: TemplateRef<any>
  ): void {
    if (!id) {
      return;
    }
    this.pendingUnlinkKind = kind;
    this.pendingUnlinkId = id;
    if (kind === 'insurance') {
      this.unlinkConfirmTitle = 'Insurance';
      this.unlinkConfirmMessage = 'Are you sure you want to unlink this insurance?';
    } else if (kind === 'case') {
      this.unlinkConfirmTitle = 'Case';
      this.unlinkConfirmMessage = 'Are you sure you want to unlink this case?';
    } else if (kind === 'asset') {
      this.unlinkConfirmTitle = 'Asset';
      this.unlinkConfirmMessage = 'Are you sure you want to unlink this asset?';
    } else {
      this.unlinkConfirmTitle = 'Contract';
      this.unlinkConfirmMessage = 'Are you sure you want to unlink this contract?';
    }
    this.modalService.open(content, { ariaLabelledBy: 'unlink-confirm-title', size: 'sm', backdrop: 'static' });
  }

  closeUnlinkConfirmModal(): void {
    this.pendingUnlinkKind = null;
    this.pendingUnlinkId = null;
    this.unlinkingPending = false;
    this.modalService.dismissAll();
  }

  confirmPendingUnlink(): void {
    if (!this.pendingUnlinkKind || !this.pendingUnlinkId || this.unlinkingPending) {
      return;
    }
    const kind = this.pendingUnlinkKind;
    const id = this.pendingUnlinkId;
    this.unlinkingPending = true;

    if (kind === 'insurance') {
      this.auth.openSpinner();
      this.auth.deleteService(`insuranceMapping/${this.assetId}`, id).then(() => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.insuranceData = this.insuranceData.filter((ins: any) => ins.insuranceId !== id);
        this.notify.notify('success', 'Insurance unlinked successfully');
        this.closeUnlinkConfirmModal();
        this. queryNotification();
      }).catch((err) => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.notify.notify('error', 'Error unlinking insurance');
        console.log(err);
      });
      return;
    }

    if (kind === 'case') {
      this.auth.openSpinner();
      this.auth.deleteService('caseAssetMapping', id).then(() => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.queryCaseData();
        this.queryAll();
        this.notify.notify('success', 'Case unlinked successfully');
        this.closeUnlinkConfirmModal();
      }).catch((err) => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.notify.notify('error', 'Error unlinking case');
        console.log(err);
      });
      return;
    }

    if (kind === 'asset') {
      this.auth.openSpinner();
      this.auth.deleteService(`asset/link/${this.assetId}`, id).then((data: any) => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.queryLinkedAssets();
        this.notify.notify('success', data?.message || 'Assets unlinked successfully');
        this.closeUnlinkConfirmModal();
      }).catch((err) => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.notify.notify('error', err?.error?.message || 'Error unlinking asset');
        console.log(err);
      });
      return;
    }

    this.auth.openSpinner();
    this.auth.deleteService(`contractMapping/${this.assetId}`, id).then(() => {
      this.auth.closeSpinner();
      this.unlinkingPending = false;
      this.contractData = this.contractData.filter((con: any) => con.id !== id);
      this.notify.notify('success', 'Contract unlinked successfully');
      this. queryNotification();
      this.closeUnlinkConfirmModal();
    }).catch((err) => {
      this.auth.closeSpinner();
      this.unlinkingPending = false;
      this.notify.notify('error', 'Error unlinking contract');
      console.log(err);
    });
  }

unlinkSpare(spareId: string): void {
  this.auth.openSpinner();
  this.auth.deleteService(`spareMapping/${this.assetId}`, spareId).then((data: any) => {
    this.auth.closeSpinner();
    this.spareData = this.spareData.filter(
      (spare: any) => spare.spareId !== spareId 
    );
    this.notify.notify('success', 'Spare unlinked successfully');
  }).catch((err) => {
    this.auth.closeSpinner();
    this.notify.notify('error', 'Error unlinking spare');
    console.log(err);
  });
}

openDeleteSpareModal(spareId: string, content: any): void {
  if (!spareId) {
    this.notify.notify('error', 'Unable to identify part');
    return;
  }
  this.spareIdToDelete = spareId;
  this.spareDeleteReason = 'RETURN_TO_STOCK';
  this.modalService.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
}

closeDeleteSpareModal(): void {
  this.spareIdToDelete = null;
  this.spareDeleteReason = 'RETURN_TO_STOCK';
  this.deletingSpare = false;
  this.modalService.dismissAll();
}

confirmUnlinkSpare(): void {
  if (!this.spareIdToDelete) {
    this.notify.notify('error', 'Unable to identify part');
    return;
  }
  this.deletingSpare = true;
  this.auth.openSpinner();
  this.auth.deleteService(`spareMapping/${this.assetId}`, this.spareIdToDelete, {
    reason: this.spareDeleteReason
  }).then(() => {
    this.auth.closeSpinner();
    this.spareData = this.spareData.filter(
      (spare: any) => spare.spareId !== this.spareIdToDelete
    );
    this.notify.notify('success', 'Spare unlinked successfully');
    this.closeDeleteSpareModal();
  }).catch((err) => {
    this.auth.closeSpinner();
    this.deletingSpare = false;
    this.notify.notify('error', 'Error unlinking spare');
    console.log(err);
  });
}
  viewCase(caseId: string): void {
    this.router.navigate([`/${this.lang.getLanguage()}/case-detail/${caseId}`]);
  }

  // Condition Assessment Methods
  queryConditionHistory(): void {
    if (!this.showConditionTab) return;
    this.auth.queryService(`assetCondition/asset/${this.assetId}`).then((data: any) => {
      this.conditionData = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  openConditionForm(): void {
    const mdW = document.getElementById("conditionForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.conditionForm.reset();
  }

  closeConditionForm(): void {
    const mdW = document.getElementById("conditionForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.conditionForm.reset();
  }

  submitCondition(): void {
    if (this.conditionForm.valid) {
      this.auth.openSpinner();
      const formData = {
        ...this.conditionForm.value,
        assetId: this.assetId,
        isCurrent: true
      };
      this.auth.createService("assetCondition", formData).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.closeConditionForm();
          this.queryConditionHistory();
          this.notify.notify('success', 'Condition assessment created successfully');
        } else {
          this.notify.notify('error', data.message || 'Error creating condition assessment');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error creating condition assessment');
        console.log(err);
      });
    }
  }

  // Valuation Methods (loaded for header and optionally Valuation tab)
  queryValuationHistory(): void {
    this.auth.queryService(`assetValuation/asset/${this.assetId}`).then((data: any) => {
      this.valuationData = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  openValuationForm(): void {
    const mdW = document.getElementById("valuationForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.valuationForm.reset();
  }

  closeValuationForm(): void {
    const mdW = document.getElementById("valuationForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.valuationForm.reset();
  }

  submitValuation(): void {
    if (this.valuationForm.valid) {
      this.auth.openSpinner();
      const formData = {
        ...this.valuationForm.value,
        assetId: this.assetId,
        isCurrent: true
      };
      this.auth.createService("assetValuation", formData).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.closeValuationForm();
          this.queryValuationHistory();
          this.notify.notify('success', 'Valuation created successfully');
        } else {
          this.notify.notify('error', data.message || 'Error creating valuation');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error creating valuation');
        console.log(err);
      });
    }
  }

  // Lifecycle Status Methods
  queryLifecycleStatus(): void {
    if (!this.showLifecycleTab) return;
    this.auth.queryService(`assetLifecycleStatus/asset/${this.assetId}`).then((data: any) => {
      this.lifecycleStatusData = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  openLifecycleStatusForm(): void {
    const mdW = document.getElementById("lifecycleStatusForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.lifecycleStatusForm.reset();
  }

  closeLifecycleStatusForm(): void {
    const mdW = document.getElementById("lifecycleStatusForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.lifecycleStatusForm.reset();
  }

  changeLifecycleStatus(): void {
    if (this.lifecycleStatusForm.valid) {
      this.auth.openSpinner();
      // First check if approval is required
      this.workflowService.validateTransition(this.assetId, this.lifecycleStatusForm.value.toStatus).then((requiresApproval: boolean) => {
        if (requiresApproval) {
          // Create approval request
          this.workflowService.requestApproval(this.assetId, this.lifecycleStatusForm.value.toStatus, {
            reason: this.lifecycleStatusForm.value.changeReason
          }).then((data: any) => {
            this.auth.closeSpinner();
            if (data.code === '0000') {
              this.closeLifecycleStatusForm();
              this.notify.notify('success', 'Approval request created successfully');
            } else {
              this.notify.notify('error', data.message || 'Error creating approval request');
            }
          }).catch((err) => {
            this.auth.closeSpinner();
            this.notify.notify('error', 'Error creating approval request');
            console.log(err);
          });
        } else {
          // Direct status change
          const formData = {
            assetId: this.assetId,
            toStatus: this.lifecycleStatusForm.value.toStatus,
            reason: this.lifecycleStatusForm.value.changeReason,
            documentId: this.lifecycleStatusForm.value.supportingDocumentId
          };
          this.auth.createService("assetLifecycleStatus", formData).then((data: any) => {
            this.auth.closeSpinner();
            if (data.code === '0000') {
              this.closeLifecycleStatusForm();
              this.queryLifecycleStatus();
              this.query(this.assetId);
              this.notify.notify('success', 'Lifecycle status changed successfully');
            } else {
              this.notify.notify('error', data.message || 'Error changing lifecycle status');
            }
          }).catch((err) => {
            this.auth.closeSpinner();
            this.notify.notify('error', 'Error changing lifecycle status');
            console.log(err);
          });
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error validating transition');
        console.log(err);
      });
    }
  }

  // Custody Transfer Methods
  queryCustodyTransfers(): void {
    if (!this.showCustodyTab) return;
    this.auth.queryService(`assetCustodyTransfer/asset/${this.assetId}`).then((data: any) => {
      this.custodyTransferData = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  openCustodyTransferForm(): void {
    const mdW = document.getElementById("custodyTransferForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.custodyTransferForm.reset();
  }

  closeCustodyTransferForm(): void {
    const mdW = document.getElementById("custodyTransferForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.custodyTransferForm.reset();
  }

  submitCustodyTransfer(): void {
    if (this.custodyTransferForm.valid) {
      this.auth.openSpinner();
      const formData = {
        ...this.custodyTransferForm.value,
        assetId: this.assetId
      };
      this.auth.createService("assetCustodyTransfer", formData).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.closeCustodyTransferForm();
          this.queryCustodyTransfers();
          this.query(this.assetId);
          this.notify.notify('success', 'Custody transfer recorded successfully');
        } else {
          this.notify.notify('error', data.message || 'Error recording custody transfer');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error recording custody transfer');
        console.log(err);
      });
    }
  }

  // Ownership Methods
  queryOwnershipHistory(): void {
    if (!this.showOwnershipTab) return;
    this.auth.queryService(`assetOwnership/asset/${this.assetId}`).then((data: any) => {
      this.ownershipData = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  openOwnershipForm(): void {
    const mdW = document.getElementById("ownershipForm");
    mdW?.classList.remove("hide");
    mdW?.classList.add("show");
    this.ownershipForm.reset();
  }

  closeOwnershipForm(): void {
    const mdW = document.getElementById("ownershipForm");
    mdW?.classList.remove("show");
    mdW?.classList.add("hide");
    this.ownershipForm.reset();
  }

  submitOwnershipChange(): void {
    if (this.ownershipForm.valid) {
      this.auth.openSpinner();
      const formData = {
        assetId: this.assetId,
        ownership: this.ownershipForm.value
      };
      this.auth.createService("assetOwnership", formData).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.closeOwnershipForm();
          this.queryOwnershipHistory();
          this.notify.notify('success', 'Ownership changed successfully');
        } else {
          this.notify.notify('error', data.message || 'Error changing ownership');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error changing ownership');
        console.log(err);
      });
    }
  }

  /**
   * Automatically track chain-of-custody changes when asset location or assignment changes
   * This method detects changes in location (site, building, room, department) or assignment (assignedTo)
   * and automatically creates a custody transfer record
   */
  private autoTrackCustodyChanges(previousState: any, newState: any, changeType: string = 'UPDATE'): void {
    // Only track if custody tab is enabled
    if (!this.showCustodyTab) {
      return;
    }

    const changes: string[] = [];
    let fromCustodian = '';
    let toCustodian = '';
    let locationFrom = '';
    let locationTo = '';
    let transferReason = '';

    // Check for location changes
    const locationFields = ['site', 'building', 'room', 'department'];
    const locationChanged = locationFields.some(field => {
      const prev = previousState[field] || '';
      const curr = newState[field] || '';
      if (prev !== curr && prev !== '' && curr !== '') {
        changes.push(`${field}: ${prev} → ${curr}`);
        return true;
      }
      return false;
    });

    // Check for assignment changes
    const assignmentChanged = previousState.assignedTo !== newState.assignedTo && 
                              previousState.assignedTo && newState.assignedTo;

    // If no relevant changes, skip
    if (!locationChanged && !assignmentChanged) {
      return;
    }

    // Build location strings
    if (locationChanged) {
      locationFrom = this.buildLocationString(previousState);
      locationTo = this.buildLocationString(newState);
    }

    // Get custodian names
    if (assignmentChanged) {
      // Try to get user names from masterData or previous asset data
      fromCustodian = previousState.assignedToName || previousState.assignedTo || 'Previous Assignee';
      toCustodian = newState.assignedToName || newState.assignedTo || 'New Assignee';
    } else {
      // Use current user as custodian for location-only changes
      const user = this.getCurrentUser();
      fromCustodian = user?.userName || user?.userEmail || 'System';
      toCustodian = user?.userName || user?.userEmail || 'System';
    }

    // Build transfer reason
    if (locationChanged && assignmentChanged) {
      transferReason = `Automatic tracking: Location and assignment changed. ${changes.join('; ')}`;
    } else if (locationChanged) {
      transferReason = `Automatic tracking: Location changed. ${changes.join('; ')}`;
    } else if (assignmentChanged) {
      transferReason = `Automatic tracking: Assignment changed from ${fromCustodian} to ${toCustodian}`;
    }

    // Create custody transfer record
    const custodyTransferData = {
      assetId: this.assetId || newState.assetId,
      transferDate: new Date().toISOString().split('T')[0],
      fromCustodianName: fromCustodian,
      toCustodianName: toCustodian,
      locationFrom: locationFrom || 'Previous Location',
      locationTo: locationTo || 'New Location',
      transferReason: transferReason,
      transferType: 'AUTOMATIC',
      changeType: changeType
    };

    // Create custody transfer asynchronously (don't block the main operation)
    this.auth.createService("assetCustodyTransfer", custodyTransferData)
      .then((data: any) => {
        if (data.code === '0000') {
          // Refresh custody transfers list
          this.queryCustodyTransfers();
          // Log audit trail
          this.auditService.logAssetOperation(
            'UPDATE' as any,
            this.assetId || newState.assetId,
            newState.assetName || 'Asset',
            previousState,
            newState,
            'SUCCESS' as any,
            { automaticCustodyTransfer: true, changeType: changeType }
          );
        }
      })
      .catch((err) => {
        // Log error but don't throw - custody tracking failures shouldn't break operations
        console.error('Automatic custody tracking failed:', err);
      });
  }

  /**
   * Build a location string from asset state
   */
  private buildLocationString(state: any): string {
    const parts: string[] = [];
    if (state.siteName) parts.push(`Site: ${state.siteName}`);
    if (state.buildingName) parts.push(`Building: ${state.buildingName}`);
    if (state.roomName) parts.push(`Room: ${state.roomName}`);
    if (state.departmentName) parts.push(`Dept: ${state.departmentName}`);
    
    // Fallback to IDs if names not available
    if (parts.length === 0) {
      if (state.site) parts.push(`Site: ${state.site}`);
      if (state.building) parts.push(`Building: ${state.building}`);
      if (state.room) parts.push(`Room: ${state.room}`);
      if (state.department) parts.push(`Dept: ${state.department}`);
    }
    
    return parts.length > 0 ? parts.join(', ') : 'Unknown Location';
  }

  /**
   * Get current user from localStorage
   */
  private getCurrentUser(): any {
    try {
      const userStr = localStorage.getItem('user');
      if (userStr) {
        return JSON.parse(userStr);
      }
    } catch (err) {
      console.error('Error getting current user:', err);
    }
    return null;
  }

  getFieldError(controlName: string, label: string): string {
  const c = this.contractForm.get(controlName);
  if (!c || !(c.touched || c.dirty) || !c.errors) return '';
  if (c.errors['required'])      return `${label} is required.`;
  if (c.errors['minlength'])     return `${label} must be at least ${c.errors['minlength'].requiredLength} characters.`;
  if (c.errors['maxlength'])     return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
  if (c.errors['pattern'])       return `${label} format is invalid.`;
  if (c.errors['min'])           return `${label} must be at least ${c.errors['min'].min}.`;
  if (c.errors['positiveInteger']) return `${label} must be a whole number.`;
  if (c.errors['range'])         return `${label} must be between ${c.errors['range'].min} and ${c.errors['range'].max}.`;
  return `${label} is invalid.`;
}
}
