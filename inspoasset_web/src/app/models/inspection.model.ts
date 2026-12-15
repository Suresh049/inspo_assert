/**
 * Inspection feature models: forms (templates with checklist), inspections (instances), responses.
 */

export type InspectionFormItemType =
  | 'YES_NO'
  | 'PASS_FAIL'
  | 'TEXT'
  | 'NUMBER'
  | 'DATE'
  | 'IMAGE'
  | 'PHOTO'
  | 'VIDEO'
  | 'AUDIO'
  | 'SINGLE_CHOICE';

export type InspectionFormStatus = 'DRAFT' | 'ACTIVE' | 'INACTIVE';

export type InspectionStatus = 'SCHEDULED' | 'DRAFT' | 'IN_PROGRESS' | 'OVERDUE' | 'SUBMITTED' | 'COMPLETED' | 'CANCELLED';

export interface InspectionForm {
  formId?: string;
  name: string;
  description?: string;
  version?: number;
  status?: InspectionFormStatus;
  itemCount?: number;
  /** Assets linked to this form (multi-select in UI). */
  assetIds?: string[];
  assetData?: { assetId: string; assetName: string }[];
  /** Display helper from API (e.g. comma-separated names). */
  assetNames?: string;
  items?: InspectionFormItem[];
}

export interface InspectionFormItem {
  formItemId?: string;
  formId?: string;
  sequence: number;
  spareId?:  string;
  label: string;
  itemType: InspectionFormItemType;
  required: boolean;
  options?: string[]; // JSON array for SINGLE_CHOICE
  /** Prefilled answer on GET inspection `checkListItems[].items[]`. */
  value?: string | number | null;
  passFail?: boolean;
  partName?: string; // for displaying part name in checklist when item is linked to a part
}

/** Checklist items grouped by spare part name within one form. */
export interface InspectionCheckListPartGroup {
  partName: string;
  spareId?: string;
  items: InspectionFormItem[];
}

/** One form's checklist block from GET inspection (`checkListItems`). */
export interface InspectionCheckListGroup {
  formId?: string;
  formName?: string;
  items: InspectionFormItem[];
  /** Items grouped by `partName` for card-by-card display. */
  partGroups?: InspectionCheckListPartGroup[];
}

/** Form metadata on inspection (`formData`). */
export interface InspectionFormSummary {
  formId?: string;
  name?: string;
  description?: string;
}
export interface VendorServiceType {
  serviceTypeId?: string;
   serviceType?: string;
    description?: string;
}
/** Suggestion spare line item on inspection (save / submit / complete payloads). */
export interface InspectionSuggestionPartEntry {
  partId: string;
  quantity: number;
}

export interface Inspection {
  inspectionId?: string;
  /** Present when the inspection is linked to a support ticket / incident. */
  incidentId?: string;
  /** From inspection list page API: ticket already created for this inspection. */
  isIncidentPresent?: boolean;
  formId?: string;
  /** Multiple forms on one inspection (API `formIds`). */
  formIds?: string[];
  formVersion?: number; // form version at creation (Phase 2)
  formName?: string;
  /** Grouped checklist from API (`checkListItems`). */
  checkListItems?: InspectionCheckListGroup[];
  /** Form names/descriptions (`formData`). */
  formData?: InspectionFormSummary[];
  inspectorId?: string;
  inspectorName?: string;
  scheduledDate: string;
  overdueDate?: string;
  completedDate?: string;
  status: InspectionStatus;
  assetId?: string;
  assetName?: string;
  siteId?: string;
  siteName?: string;
  locationId?: string;
  auditId?: string;
  form?: InspectionForm;
  items?: InspectionFormItem[];
  responses?: InspectionResponse[];
  /** Suggestion parts: `{ partId, quantity }[]` (API); legacy `string[]` + `partsQty` may still appear from older data. */
  parts?: InspectionSuggestionPartEntry[] | string[];
  /** @deprecated Legacy parallel array to `parts` when `parts` was `string[]`. */
  partsQty?: number[];
  spareId?: string[];
  serviceTypeId?: string[];
  spareName?: string;
  serviceTypeName?: string;
  serviceTypes?: VendorServiceType[];
  inspectionType?: string;
  /** When true: Preventive; when false: Breakdown. */
  scheduled?: boolean;
}

/** Phase 2: Inspection schedule (e.g. formId, siteId, frequency) for generating due inspections */
export type InspectionScheduleFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY';

export interface InspectionSchedule {
  scheduleId?: string;
  formId: string;
  formName?: string;
  /** Date when schedule starts generating inspections (yyyy-MM-dd). */
  startDate?: string;
  siteId?: string;
  siteName?: string;
  /** When set, generation targets these assets (optional; multi-select in UI). */
  assetIds?: string[];
  /** Display helper from API (e.g. comma-separated names). */
  assetNames?: string;
  /** Optional default inspector when generated inspections are created. */
  inspectorId?: string;
  inspectorName?: string;
  frequency: InspectionScheduleFrequency;
  lastRun?: string;
  nextDue?: string;
  active?: boolean;
  cronExpression : string;
}

export interface InspectionResponse {
  responseId?: string;
  inspectionId: string;
  formId?: string;
  formItemId: string;
  value?: string | number;
  passFail?: boolean;
  /** Canonical media list field for each response. */
  url?: string[];
  /** Media file ids (GET inspection responses). */
  fileId?: string[];
  /** Generic media URL for IMAGE/AUDIO/VIDEO; maps to backend photo_url for compatibility. */
  mediaUrl?: string;
  photoUrl?: string;
  /** When itemType is VIDEO, API may return or accept primary video URL here or in photoUrl. */
  videoUrl?: string;
  /** When itemType is AUDIO, API may return or accept primary audio URL here or in photoUrl. */
  audioUrl?: string;
  reason?: string;
}

export interface InspectionListFilter {
  formId?: string;
  status?: InspectionStatus;
  inspectorId?: string;
  assetId?: string;
  siteId?: string;
  auditId?: string;
  dateFrom?: string;
  dateTo?: string;
  /** Phase 2: when true, return inspections due (scheduled date <= today, not completed) */
  due?: boolean;
}
