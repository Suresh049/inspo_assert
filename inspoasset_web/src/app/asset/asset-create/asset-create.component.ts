import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { NotifierService } from 'angular-notifier';
import { AuthService } from '../../services/auth.service';
import { LangService } from '../../lang.service';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { getFormError } from '../../shared/utils/form-error.util';

@Component({
  selector: 'app-asset-create',
  templateUrl: './asset-create.component.html',
  styleUrls: ['./asset-create.component.scss']
})
export class AssetCreateComponent implements OnInit, OnDestroy {
  readonly assetNameMaxLength = VALIDATION.LEN_200;
  readonly serialNumberMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;
  readonly assetImageAccept = VALIDATION.ASSET_IMAGE_ACCEPT;
  readonly assetImageMaxBytes = VALIDATION.ASSET_IMAGE_MAX_BYTES;
  /** Set when asset image file fails type/size validation (optional upload). */
  assetImageError: string | null = null;
  uploadingImage = false;
filteredCategories: any[] = [];
  assetForm!: FormGroup;
  uploadForm!: FormGroup;
  ImageURL = '/assets/images/avatar/avatar-1.png';
  private readonly defaultImageUrl = '/assets/images/avatar/avatar-1.png';
  private imageObjectUrl: string | null = null;
  private uploadedAssetImageUrl: string | null = null;
  langRoute = 'en';
  masterData: any = {
    vendor: [], category: [], manufacturer: [], building: [], room: [],
    model: [], assignedTo: [], fundingSource: [], site: [], state: [], department: [], attributeDefinitions: [], assetType: []
  };
  /** Definitions applicable to the selected category (global + category-scoped) */
  attributeDefinitionsForCategory: any[] = [];
  /** Current attribute values keyed by attributeDefinitionId */
  attributeValues: Record<string, any> = {};
  saving = false;
  isEditMode = false;
  editAssetId: string | null = null;
  loading = false;
  readonly DATA_TYPE_TEXT = 'TEXT';
  readonly DATA_TYPE_NUMBER = 'NUMBER';
  readonly DATA_TYPE_DATE = 'DATE';
  readonly DATA_TYPE_BOOLEAN = 'BOOLEAN';
  readonly DATA_TYPE_LIST = 'LIST';
  showDepreciationFields = false;
  /** After Save is clicked, show errors for required dynamic attributes (not part of assetForm). */
  attributeRequiredValidationAttempted = false;
  /** When true, site/building valueChanges will not clear building/room (used during edit load). */
  private skipLocationCascadeClear = false;
  /** When true, assetTypeId valueChanges will not clear category (used during edit patch before classifications load). */
  private skipAssetTypeCategoryCascade = false;
  /** When true, manufacturer valueChanges will not clear model (used during edit patch). */
  private skipManufacturerModelCascade = false;
  /** Asset payload from GET /asset/{id}; model is patched once dropdown options are loaded. */
  private editAssetData: any = null;
  /** Search term per ng-select key (control name or 'attr_' + id) for showing clear icon when typing. */
  ngSelectSearchTerms: Record<string, string> = {};
  /** Datepicker config: disables dates after today for Purchased Date and Date Acquired (create & edit). */
  get datepickerMaxTodayConfig(): { adaptivePosition: boolean; dateInputFormat: string; maxDate: Date } {
    return {
      adaptivePosition: true,
      dateInputFormat: 'DD-MM-YYYY',
      maxDate: new Date()
    };
  }

  constructor(
    private fb: FormBuilder,
    private notifier: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private auth: AuthService,
    private datePipe: DatePipe
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      if (l) this.lang.changeLang(l);
    });
  }

  /** Whether the ng-select clear icon should show: has a selected value or user has typed search text. */
  hasNgSelectValueOrSearch(controlName: string): boolean {
    const value = this.assetForm.get(controlName)?.value;
    const search = this.ngSelectSearchTerms[controlName];
    return !!(value != null && value !== '') || !!(search?.trim());
  }

  /** Whether the attribute list ng-select clear icon should show. */
  hasAttrSelectValueOrSearch(attributeDefinitionId: string): boolean {
    const value = this.attributeValues[attributeDefinitionId];
    const search = this.ngSelectSearchTerms['attr_' + attributeDefinitionId];
    return !!(value != null && value !== '') || !!(search?.trim());
  }

  onNgSelectSearch(key: string, event: { term?: string } | string): void {
    const term = typeof event === 'string' ? event : event?.term ?? '';
    this.ngSelectSearchTerms[key] = term;
  }

  onNgSelectClose(key: string): void {
    this.ngSelectSearchTerms[key] = '';
  }

  ngOnInit(): void {
    const params = this.route.snapshot.params;
    const parentParams = this.route.parent?.snapshot?.params;
    this.langRoute = parentParams?.['language'] || params['language'] || this.lang.getLanguage() || 'en';
    this.editAssetId = params['assetId'] || null;
    this.isEditMode = !!this.editAssetId;

    this.buildForm();
    this.buildUploadForm();

    // Category depends on Asset Type selection; keep it disabled until Asset Type is chosen.
    this.filteredCategories = [];
    this.assetForm.get('category')?.disable({ emitEvent: false });

    this.loadModels();
    this.loadMasterData();
    this.assetForm.get('category')?.valueChanges.subscribe((categoryId: string) => {
      this.updateAttributeDefinitionsForCategory(categoryId);
    });
    this.assetForm.get('assetTypeId')?.valueChanges.subscribe(() => {
      if (this.skipAssetTypeCategoryCascade) return;
      const cat = this.assetForm.get('category')?.value;
      if (cat && !this.filteredCategories.some((c: any) => c.categoryId === cat)) {
        this.assetForm.get('category')?.setValue(null);
      }
    });
    this.assetForm.get('manufacturer')?.valueChanges.subscribe(() => {
      if (this.skipManufacturerModelCascade) return;
      const modelVal = this.assetForm.get('model')?.value;
      if (modelVal && !this.modelsFilteredByManufacturer.some((m: any) => this.flattenToId(m) === this.flattenToId(modelVal))) {
        this.assetForm.get('model')?.setValue(null);
      }
    });
    this.assetForm.get('site')?.valueChanges.subscribe(() => {
      if (this.skipLocationCascadeClear) return;
      this.assetForm.get('building')?.setValue(null);
      this.assetForm.get('room')?.setValue(null);
    });
    this.assetForm.get('building')?.valueChanges.subscribe(() => {
      if (this.skipLocationCascadeClear) return;
      this.assetForm.get('room')?.setValue(null);
    });
    if (this.isEditMode && this.editAssetId) {
      this.loadAssetForEdit();
    }
  }

  ngOnDestroy(): void {
    this.releaseImageObjectUrl();
  }

  updateAttributeDefinitionsForCategory(categoryId: string | null): void {
    if (!categoryId) {
      this.attributeDefinitionsForCategory = [];
      this.attributeRequiredValidationAttempted = false;
      return;
    }
    const list = this.masterData.attributeDefinitions || [];
    this.attributeDefinitionsForCategory = list.filter((d: any) =>
      d.status === 'ACTIVE' && d.categoryId != null && d.categoryId === categoryId
    ).sort((a: any, b: any) => (a.sortOrder || 0) - (b.sortOrder || 0));
    const next: Record<string, any> = { ...this.attributeValues };
    for (const d of this.attributeDefinitionsForCategory) {
      const id = d.attributeDefinitionId;
      const dt = d.dataType || this.DATA_TYPE_TEXT;
      if (!(id in next)) {
        next[id] = this.defaultEmptyForAttributeType(dt);
      } else {
        next[id] = this.normalizeAttributeValueForType(next[id], dt);
      }
    }
    this.attributeValues = next;
    this.attributeRequiredValidationAttempted = false;
  }

  /** Backend may send boolean or string for isRequired. */
  isAttributeDefinitionRequired(def: any): boolean {
    if (!def) return false;
    const r = def.isRequired;
    return r === true || r === 'true' || r === 1 || r === '1';
  }

  /** True when a required attribute has no value (uses same normalization as the inputs). */
  isRequiredAttributeValueEmpty(def: any): boolean {
    if (!this.isAttributeDefinitionRequired(def)) return false;
    const dt = def.dataType || this.DATA_TYPE_TEXT;
    const v = this.getAttributeValueForInput(def);
    switch (dt) {
      case this.DATA_TYPE_TEXT:
      case this.DATA_TYPE_DATE:
        return v == null || (typeof v === 'string' && v.trim() === '');
      case this.DATA_TYPE_NUMBER:
        return v === null || v === undefined || v === '' || (typeof v === 'number' && isNaN(v));
      case this.DATA_TYPE_BOOLEAN:
        return v !== true;
      case this.DATA_TYPE_LIST:
        return v == null || v === '';
      default:
        return v == null || v === '';
    }
  }

  shouldShowAttributeRequiredError(def: any): boolean {
    return this.attributeRequiredValidationAttempted && this.isRequiredAttributeValueEmpty(def);
  }

  getAttributeRequiredErrorMessage(def: any): string {
    if (!this.shouldShowAttributeRequiredError(def)) return '';
    return `${def.displayName || 'This field'} is required.`;
  }

  /** Empty model value per data type so inputs/ng-select never bind to `undefined`. */
  private defaultEmptyForAttributeType(dataType: string): any {
    if (dataType === this.DATA_TYPE_BOOLEAN) return false;
    if (dataType === this.DATA_TYPE_NUMBER || dataType === this.DATA_TYPE_LIST) return null;
    return '';
  }

  /**
   * Coerce API/stored values so we never show the literal string "undefined" in the UI.
   */
  private normalizeAttributeValueForType(value: any, dataType: string): any {
    const isEmpty =
      value === undefined ||
      value === null ||
      (typeof value === 'string' && value.trim().toLowerCase() === 'undefined');
    if (isEmpty) {
      return this.defaultEmptyForAttributeType(dataType);
    }
    return value;
  }

  /** Safe value for template bindings (TEXT/NUMBER/DATE/LIST). */
  getAttributeValueForInput(def: any): any {
    const id = def?.attributeDefinitionId;
    const raw = id != null ? this.attributeValues[id] : undefined;
    return this.normalizeAttributeValueForType(raw, def?.dataType || this.DATA_TYPE_TEXT);
  }

  /** Models filtered by selected Manufacturer (cascade). Active only if API provides status. */
  get modelsFilteredByManufacturer(): any[] {
    const list = this.masterData.model || [];
    const manId = this.assetForm?.get('manufacturer')?.value;
    const id = manId != null ? this.flattenToId(manId) : null;
    if (id == null || id === '') return [];
    return list.filter((m: any) => (m.makeCode ?? m.manufacturerId ?? m.makeId) == null || (m.makeCode ?? m.manufacturerId ?? m.makeId) === id);
  }

  getAllowedValuesList(def: any): string[] {
    const av = def?.allowedValues;
    if (!av || typeof av !== 'string') return [];
    return av.split(/[,;]/).map((s: string) => s.trim()).filter(Boolean);
  }

  getAttributePlaceholder(def: any): string {
    const custom = (def?.description ?? '').toString().trim();
    if (custom) return custom;
    const name = (def?.displayName ?? 'value').toString().trim();
    if (def?.dataType === this.DATA_TYPE_LIST) return `Select ${name}`;
    return `Enter ${name}`;
  }

  loadAssetAttributesForEdit(): void {
    if (!this.editAssetId) return;
    this.auth.queryService(`asset/${this.editAssetId}/attributes`, {}).then((list: any) => {
      const arr = Array.isArray(list) ? list : list?.data || [];
      const defs = this.masterData.attributeDefinitions || [];
      const map: Record<string, any> = { ...this.attributeValues };
      arr.forEach((d: any) => {
        if (d.attributeDefinitionId == null) return;
        const def = defs.find((x: any) => x.attributeDefinitionId === d.attributeDefinitionId);
        const dt = def?.dataType || this.DATA_TYPE_TEXT;
        map[d.attributeDefinitionId] = this.normalizeAttributeValueForType(d.value, dt);
      });
      this.attributeValues = map;
    }).catch(() => { });
  }

  setAttributeValue(attributeDefinitionId: string, value: any): void {
    this.attributeValues = { ...this.attributeValues, [attributeDefinitionId]: value };
  }

  buildForm(): void {
    this.assetForm = this.fb.group({
      assetId: [null],
      assetName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_200),
          AppValidators.pattern(VALIDATION.PATTERN_LABEL, VALIDATION.PATTERN_KEYS.LABEL)
        ]
      ],
      assetImage: [null],
      lastScannedDate: [null],
      description: ['', [AppValidators.maxLength(VALIDATION.LEN_500)]],
      assetState: [null, [AppValidators.required()]],
      manufacturer: [null],
      model: [null],
      serialNumber: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_SERIAL, VALIDATION.PATTERN_KEYS.SERIAL)
        ]
      ],
      purchasedOn: ['', [AppValidators.required(), AppValidators.pastOrTodayDate()]],
      category: [null, [AppValidators.required()]],
      site: [null, [AppValidators.required()]],
      cost: ['', [AppValidators.required(), AppValidators.cost()]],
      vendor: [null],
      assignedTo: [null],
      fundingSource: [null, [AppValidators.required()]],
      department: [null, [AppValidators.required()]],
      building: [null, [AppValidators.required()]],
      room: [null],
      depreciation: [false],
      assetLife: ['', [AppValidators.positiveIntegerOptional()]],
      depreciationMethod: [null],
      salvageValue: [null, [AppValidators.nonNegativeNumber(), AppValidators.pattern(VALIDATION.PATTERN_TWO_DECIMALS, VALIDATION.PATTERN_KEYS.TWO_DECIMALS)]],
      dateAcquired: ['', [AppValidators.pastOrTodayDate()]],
      depreciateRate: [''],
      assetTypeId: [null, [AppValidators.required()]],
    }, {
      validators: [this.salvageVsCostValidator, this.dateAcquiredValidator]
    });
  }
  buildUploadForm(): void {
    this.uploadForm = this.fb.group({ file: [''] });
  }

  loadMasterData(): void {
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.masterData = data || this.masterData;
      if (Array.isArray(this.masterData.model) && this.masterData.model.length > 0) {
        this.patchEditModelDropdown();
      }
      const selectedCategory = this.assetForm.get('category')?.value;
      if (selectedCategory) {
        this.updateAttributeDefinitionsForCategory(selectedCategory);
      }
      if (this.isEditMode && this.editAssetId) {
        this.loadAssetAttributesForEdit();
      }
      this.loadAssetTypes();
      this.loadActiveManufacturers();
      this.loadModels();
    }).catch(() => {
      this.loadAssetTypes();
      this.loadActiveManufacturers();
      this.loadModels();
    });
  }

  loadAssetTypes(): void {
    this.auth.queryService('assettypes', {}).then((data: any) => {
      this.masterData.assetType = Array.isArray(data) ? data : data?.data || [];
          }).catch(() => {
      this.masterData.assetType = [];
    });
  }

  loadActiveManufacturers(): void {
  this.auth.queryService('manufacturers/active', {}).then((data: any) => {
    this.masterData.manufacturer = Array.isArray(data) ? data : data?.data || [];
  }).catch(() => {
    this.masterData.manufacturer = [];
  });
}
  loadModels(): void {
    this.auth.queryService('models/active', {}).then((data: any) => {
      this.masterData.model = Array.isArray(data) ? data : data?.data || [];
      this.patchEditModelDropdown();
    }).catch(() => {
      this.patchEditModelDropdown();
    });
  }

  /** Patch model ng-select from GET /asset/{id} once listValues/models options (modelCode) are available. */
  private patchEditModelDropdown(): void {
    if (!this.isEditMode || !this.editAssetData) return;
    const modelCode = this.flattenToId(this.editAssetData.model);
    if (modelCode == null || modelCode === '') return;
    const options = this.masterData.model || [];
    if (!options.some((m: any) => m.modelCode === modelCode)) return;
    this.skipManufacturerModelCascade = true;
    this.assetForm.get('model')?.setValue(modelCode, { emitEvent: false });
    this.skipManufacturerModelCascade = false;
  }
  /**
   * Converts API date value (ISO string or date-only string) to a Date object
   * so that bsDatepicker displays correctly and validators work (same as create flow).
   */
  private parseApiDateToDate(value: any): Date | null {
    if (value == null || value === '') return null;
    if (value instanceof Date) return isNaN(value.getTime()) ? null : value;
    const s = typeof value === 'string' ? value.trim() : String(value);
    if (!s) return null;
    const isoMatch = s.match(/^(\d{4})-(\d{2})-(\d{2})/);
    if (isoMatch) {
      const d = new Date(parseInt(isoMatch[1], 10), parseInt(isoMatch[2], 10) - 1, parseInt(isoMatch[3], 10));
      return isNaN(d.getTime()) ? null : d;
    }
    const ddmmyyyyMatch = s.match(/^(\d{2})-(\d{2})-(\d{4})$/);
    if (ddmmyyyyMatch) {
      const d = new Date(parseInt(ddmmyyyyMatch[3], 10), parseInt(ddmmyyyyMatch[2], 10) - 1, parseInt(ddmmyyyyMatch[1], 10));
      return isNaN(d.getTime()) ? null : d;
    }
    const d = new Date(s);
    return isNaN(d.getTime()) ? null : d;
  }

  loadAssetForEdit(): void {
    if (!this.editAssetId) return;
    this.loading = true;
    this.auth.queryService('asset/' + this.editAssetId, {}).then((response: any) => {
      this.loading = false;
      const data = response?.data ?? response;
      if (!data) return;
      this.editAssetData = data;
      const patch: any = { ...data };
      patch.purchasedOn = this.parseApiDateToDate(data.purchasedOn) ?? data.purchasedOn;
      patch.dateAcquired = data.dateAcquired != null && data.dateAcquired !== ''
        ? this.parseApiDateToDate(data.dateAcquired) ?? data.dateAcquired
        : null;
      patch.lastScannedDate = data.lastScannedDate != null && data.lastScannedDate !== ''
        ? this.parseApiDateToDate(data.lastScannedDate) ?? data.lastScannedDate
        : null;
      // Defer model until listValues/models options (modelCode) are loaded; avoids ng-select blank selection.
      delete patch.model;
      this.skipLocationCascadeClear = true;
      this.skipAssetTypeCategoryCascade = true;
      this.skipManufacturerModelCascade = true;
      this.assetForm.patchValue(patch);
      this.patchEditModelDropdown();
      setTimeout(() => {
        this.skipLocationCascadeClear = false;
        this.skipAssetTypeCategoryCascade = false;
        this.skipManufacturerModelCascade = false;
      }, 0);
      this.assetForm.get('assetId')?.disable();
      this.uploadedAssetImageUrl = data.assetImage || null;
      this.setImagePreview(this.uploadedAssetImageUrl);
      if (data.assetTypeId) {
        this.onAssetTypeChange(data.assetTypeId, { clearCategory: false });
      } else {
        this.filteredCategories = [];
      }
      const isDepreciation =
        data.depreciation === true ||
        data.depreciation === 'true' ||
        data.depreciation === 1 ||
        data.depreciation === '1';
      setTimeout(() => {
        if (isDepreciation) {
          this.setDepreciationYes();
        } else {
          this.setDepreciationNo();
        }
      }, 0);
      // if (data.depreciation) this.setDepreciationYes();
      // else this.setDepreciationNo();
      this.updateAttributeDefinitionsForCategory(data.category || null);
      this.loadAssetAttributesForEdit();
    }).catch(() => {
      this.loading = false;
      this.notifier.notify('error', 'Failed to load asset.');
    });
  }

  backToList(): void {
    this.router.navigate([`/${this.langRoute}/home/asset-list`]);
  }

  private coerceAssetPayloadForApi(p: any): void {
    if (p == null) return;
    if (typeof p.assetName === 'string') p.assetName = p.assetName.trim();
    if (typeof p.serialNumber === 'string') p.serialNumber = p.serialNumber.trim();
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


  save(): void {
    if (this.attributeDefinitionsForCategory.length > 0) {
      this.attributeRequiredValidationAttempted = true;
    }

    this.assetForm.markAllAsTouched();
    if (!this.assetForm.valid) {
      Object.keys(this.assetForm.controls).forEach(key => {
        this.assetForm.get(key)?.markAsTouched({ onlySelf: true });
      });
      return;
    }

    if (this.attributeDefinitionsForCategory.length > 0) {
      const missingRequiredAttr = this.attributeDefinitionsForCategory.some(
        (d: any) => this.isAttributeDefinitionRequired(d) && this.isRequiredAttributeValueEmpty(d)
      );
      if (missingRequiredAttr) {
        return;
      }
    }

    this.saving = true;


    const value = this.preparePayload(this.assetForm.getRawValue());
    value.assetImage = this.uploadedAssetImageUrl;

    const saveAttributes = (assetId: string) => {
      if (this.attributeDefinitionsForCategory.length === 0) return Promise.resolve();
      const payload = this.attributeDefinitionsForCategory
        .filter((d: any) =>
          this.attributeValues[d.attributeDefinitionId] !== undefined &&
          this.attributeValues[d.attributeDefinitionId] !== null &&
          this.attributeValues[d.attributeDefinitionId] !== ''
        )
        .map((d: any) => ({
          attributeDefinitionId: d.attributeDefinitionId,
          value: this.attributeValues[d.attributeDefinitionId]
        }));
      if (payload.length === 0) return Promise.resolve();
      return this.auth.updateService(`asset/${assetId}/attributes`, payload);
    };

    if (this.isEditMode && this.editAssetId) {

      value.assetId = this.editAssetId;
      console.log('UPDATE payload:', JSON.stringify(value, null, 2));

      this.auth.updateService('asset', value).then(() => {
        return saveAttributes(this.editAssetId!).then(() => {
          this.saving = false;
          this.notifier.notify('success', 'Asset updated successfully.');
          this.router.navigate([`/${this.langRoute}/home/asset-list`]);
        });
      }).catch(() => {
        this.saving = false;
        this.notifier.notify('error', 'Failed to update asset.');
      });

    } else {

      console.log('CREATE payload:', JSON.stringify(value, null, 2));

      this.auth.createService('asset', value).then((data: any) => {
        const created = data?.data ?? data;
        const assetId = created?.assetId ?? created?.asset_id;
        if (data?.code === '0000' && assetId) {
          return saveAttributes(assetId).then(() => {
            this.saving = false;
            this.notifier.notify('success', 'Asset created successfully.');
            this.router.navigate([`/${this.langRoute}/home/asset-list`]);
          });
        }
        this.saving = false;
        this.notifier.notify(data?.code === '0000' ? 'success' : 'error', data?.message || 'Failed to create asset.');
        if (data?.code === '0000') this.router.navigate([`/${this.langRoute}/home/asset-list`]);
        return undefined;
      }).catch(() => {
        this.saving = false;
        this.notifier.notify('error', 'Failed to create asset.');
      });
    }
  }
  onChangeLocation(content: string): void {
    const id = this.assetForm.get(content)?.value;
    if (!id) return;
    const param = content === 'site' ? 'siteId' : 'locationId';
    this.auth.createService(`getByLocationType/${param}`, [id]).then((res: any) => {
      if (content === 'siteId' || content === 'site') this.masterData.building = res?.buildings || [];
      else this.masterData.room = res?.rooms || [];
    }).catch(() => { });
  }

  setDepreciationYes(): void {
    this.showDepreciationFields = true;
    this.assetForm.get('depreciation')?.setValue(true);
    this.assetForm.get('depreciationMethod')?.setValidators([AppValidators.required()]);
    this.assetForm.get('depreciationMethod')?.updateValueAndValidity();
    this.assetForm.get('assetLife')?.setValidators([AppValidators.positiveIntegerOptional()]);
    this.assetForm.get('assetLife')?.updateValueAndValidity();
    this.assetForm.get('salvageValue')?.setValidators([
      AppValidators.nonNegativeNumber(),
      AppValidators.pattern(VALIDATION.PATTERN_TWO_DECIMALS, VALIDATION.PATTERN_KEYS.TWO_DECIMALS)
    ]);
    this.assetForm.get('salvageValue')?.updateValueAndValidity();
    this.assetForm.get('dateAcquired')?.setValidators([AppValidators.pastOrTodayDate()]);
    this.assetForm.get('dateAcquired')?.updateValueAndValidity();
  }
  setDepreciationNo(): void {
    this.attributeRequiredValidationAttempted = false;
    this.showDepreciationFields = false;
    this.assetForm.get('depreciation')?.setValue(false);
    ['depreciationMethod', 'assetLife', 'salvageValue', 'dateAcquired', 'depreciateRate'].forEach(k => {
      this.assetForm.get(k)?.setValue(null);
      this.assetForm.get(k)?.clearValidators();
      this.assetForm.get(k)?.updateValueAndValidity();
    });
  }

  formValidAndTouched(controlName: string): boolean {
    return formValidAndTouchedUtil(this.assetForm, controlName);
  }

  getError(controlName: string, label?: string): string {
    return getFormError(this.assetForm.get(controlName), label);
  }

  onFileSelect(event: any, key: string): void {
    this.assetImageError = null;
    if (!event?.target?.files?.length || key !== 'assetImage') return;
    const file = event.target.files[0] as File;
    const ext = '.' + (file.name.split('.').pop() || '').toLowerCase();
    const allowed: readonly string[] = VALIDATION.ASSET_IMAGE_EXTENSIONS;
    if (!allowed.includes(ext)) {
      this.assetImageError = 'Only JPG, JPEG, PNG and WEBP images are allowed.';
      return;
    }
    if (file.size > VALIDATION.ASSET_IMAGE_MAX_BYTES) {
      this.assetImageError = 'Image must be 5 MB or smaller.';
      return;
    }
    this.uploadForm.get('file')?.setValue(file);
    this.uploadImage(key);
  }

  /** Map upload response (`fileId`, `/download/{fileId}`) to a value stored on asset.assetImage. */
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
    if (fileId) {
      return fileId;
    }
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

  uploadImage(key: string): void {
    const file = this.uploadForm.get('file')?.value;
    if (!file) return;
    const formData = new FormData();
    formData.append('file', file);
    this.uploadingImage = true;
    this.assetImageError = null;
    this.auth.openSpinner();
    this.auth.UPLOAD('files/multi/upload', formData).then((data: any) => {
      this.auth.closeSpinner();
      this.uploadingImage = false;
      if (!this.isUploadApiSuccess(data)) {
        this.assetImageError = data?.message || 'Upload failed. Please try again.';
        return;
      }
      const imageRef = this.extractUploadedAssetImageRef(data);
      if (!imageRef || key !== 'assetImage') {
        if (key === 'assetImage') {
          this.assetImageError = 'Upload did not return a file reference.';
        }
        return;
      }
      this.uploadedAssetImageUrl = imageRef;
      void this.setImagePreview(imageRef);
      if (this.isEditMode && this.editAssetId) {
        void this.persistAssetImageAfterUpload(imageRef);
      }
    }).catch(() => {
      this.auth.closeSpinner();
      this.uploadingImage = false;
      this.assetImageError = 'Upload failed. Please try again.';
    });
  }

  /** Download the current asset image via GET /files/download/{fileId}. */
  downloadAssetImage(event?: Event): void {
    event?.preventDefault();
    const sourceUrl = this.uploadedAssetImageUrl;
    if (!sourceUrl) return;
    const downloadUrl = this.auth.resolveFileDownloadUrl(sourceUrl);
    if (!downloadUrl) return;
    this.auth.getMediaBlobUrl(downloadUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notifier.notify('error', 'Unable to download image.');
        return;
      }
      const anchor = document.createElement('a');
      anchor.href = blobUrl;
      anchor.download = this.getAssetImageDownloadName();
      anchor.rel = 'noopener';
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notifier.notify('error', 'Unable to download image.'));
  }

  private getAssetImageDownloadName(): string {
    const assetName = String(this.assetForm.get('assetName')?.value ?? 'asset').trim() || 'asset';
    const safe = assetName.replace(/[^\w\-]+/g, '_').slice(0, 80);
    return `${safe}-image.jpg`;
  }

  hasUploadedAssetImage(): boolean {
    return !!(this.uploadedAssetImageUrl && String(this.uploadedAssetImageUrl).trim());
  }

  private persistAssetImageAfterUpload(imageRef: string): Promise<void> {
    const payload = this.preparePayload(this.assetForm.getRawValue());
    payload.assetId = this.editAssetId;
    payload.assetImage = imageRef;
    return this.auth.updateService('asset', payload).then((res: any) => {
      if (res?.code != null && res.code !== '' && res.code !== '0000') {
        this.notifier.notify('error', res?.message || 'Failed to save image.');
        return;
      }
      if (this.editAssetData) {
        this.editAssetData.assetImage = imageRef;
      }
      this.notifier.notify('success', 'Image saved.');
    }).catch(() => {
      this.notifier.notify('error', 'Failed to save image.');
    });
  }

  private async setImagePreview(sourceUrl: string | null | undefined): Promise<void> {
    if (!sourceUrl) {
      this.releaseImageObjectUrl();
      this.ImageURL = this.defaultImageUrl;
      return;
    }
    const normalized = this.auth.resolveFileDownloadUrl(sourceUrl);
    const blobUrl = await this.auth.getImageBlobUrl(normalized || sourceUrl);
    this.releaseImageObjectUrl();
    if (blobUrl) {
      this.imageObjectUrl = blobUrl;
      this.ImageURL = blobUrl;
      return;
    }
    this.ImageURL = normalized || sourceUrl;
  }

  private releaseImageObjectUrl(): void {
    if (this.imageObjectUrl) {
      URL.revokeObjectURL(this.imageObjectUrl);
      this.imageObjectUrl = null;
    }
  }
  private flattenToId(v: any): any {
    if (v === null || v === undefined) return null;
    if (typeof v !== 'object' || v instanceof Date || Array.isArray(v)) return v;
    return v?.id
      ?? v?.modelCode
      ?? v?.modelId
      ?? v?.categoryId
      ?? v?.vendorId
      ?? v?.departmentId
      ?? v?.siteId
      ?? v?.buildingId
      ?? v?.roomId
      ?? v?.fundId
      ?? v?.userId
      ?? v?.assetStateId
      ?? v?.makeCode
      ?? v?.code
      ?? v?.value
      ?? v?.name
      ?? v['$ngOptionLabel']
      ?? null;
  }
  private preparePayload(raw: any): any {
    const value = { ...raw };


    Object.keys(value).forEach(key => {
      value[key] = this.flattenToId(value[key]);
    });


    const localDateTimeFields = ['purchasedOn', 'lastScannedDate', 'dateAcquired'];
    localDateTimeFields.forEach(field => {
      const d = value[field];
      if (!d) { value[field] = null; return; }
      if (d instanceof Date) {
        const yyyy = d.getFullYear();
        const mm = String(d.getMonth() + 1).padStart(2, '0');
        const dd = String(d.getDate()).padStart(2, '0');
        value[field] = `${yyyy}-${mm}-${dd}T00:00:00`;
      } else if (typeof d === 'string' && d.match(/^\d{4}-\d{2}-\d{2}$/)) {
        value[field] = `${d}T00:00:00`;
      } else if (typeof d === 'string' && d.includes('T')) {
        value[field] = d.split('.')[0].replace('Z', '');
      } else if (typeof d === 'string' && d.match(/^\d{2}-\d{2}-\d{4}$/)) {
        const [dd2, mm2, yyyy2] = d.split('-');
        value[field] = `${yyyy2}-${mm2}-${dd2}T00:00:00`;
      }
    });


    Object.keys(value).forEach(key => {
      if (value[key] === '') value[key] = null;
    });


    this.coerceAssetPayloadForApi(value);

    return value;
  }

  salvageVsCostValidator = (group: FormGroup) => {
    const costRaw = group.get('cost')?.value;
    const salvageRaw = group.get('salvageValue')?.value;
    if (costRaw === null || costRaw === '' || salvageRaw === null || salvageRaw === '') return null;
    const cost = parseFloat(String(costRaw));
    const salvage = parseFloat(String(salvageRaw));
    if (!isNaN(cost) && !isNaN(salvage) && salvage > cost) {
      return { salvageExceedsCost: true };
    }
    return null;
  };

  dateAcquiredValidator = (group: FormGroup) => {
    const purchasedOn = group.get('purchasedOn')?.value;
    const dateAcquired = group.get('dateAcquired')?.value;
    if (!purchasedOn || !dateAcquired) return null;

    const parseDate = (d: any): Date | null => {
      if (!d) return null;
      if (d instanceof Date) return d;

      if (typeof d === 'string' && /^\d{2}-\d{2}-\d{4}$/.test(d)) {
        const [dd, mm, yyyy] = d.split('-');
        return new Date(`${yyyy}-${mm}-${dd}`);
      }

      if (typeof d === 'string' && d.includes('T')) {
        return new Date(d.split('T')[0]);
      }
      return new Date(d);
    };

    const p = parseDate(purchasedOn);
    const a = parseDate(dateAcquired);

    if (p && a && !isNaN(p.getTime()) && !isNaN(a.getTime()) && a < p) {
      return { dateAcquiredBeforePurchase: true };
    }
    return null;
  };

  preventNegativeInput(event: KeyboardEvent): void {
    if (event.key === '-' || event.key === 'e' || event.key === '+') {
      event.preventDefault();
    }
  }
  /**
   * Load categories for the selected asset type via GET /rest/api/v1/asset/{assetTypeId}/classifications.
   * @param clearCategory false when hydrating edit form so patched category id is kept until options load.
   */
  onAssetTypeChange(assetTypeId: any, opts?: { clearCategory?: boolean }): void {
    const clearCategory = opts?.clearCategory !== false;
    const id =
      assetTypeId != null && assetTypeId !== ''
        ? (this.flattenToId(assetTypeId) ?? assetTypeId)
        : null;

    const categoryCtrl = this.assetForm.get('category');
    this.filteredCategories = [];

    // Category list depends on asset type; disable category until asset type is selected.
    if (id == null || id === '') {
      if (clearCategory) categoryCtrl?.setValue(null);
      categoryCtrl?.disable({ emitEvent: false });
      return;
    }

    categoryCtrl?.enable({ emitEvent: false });
    if (clearCategory) {
      categoryCtrl?.setValue(null);
    }

    this.auth
      .queryService(`asset/${encodeURIComponent(String(id))}/classifications`)
      .then((data: any) => {
        // API returns: { code, message, data: [...] }
        const list = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
        this.filteredCategories = list;
        const currentCategory = categoryCtrl?.value;
        if (currentCategory && list.some((c: any) => c.categoryId === currentCategory)) {
          this.updateAttributeDefinitionsForCategory(currentCategory);
        }
      })
      .catch((err) => {
        console.log(err);
        this.filteredCategories = [];
      });
  }
}
