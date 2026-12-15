import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import {
  InspectionForm,
  InspectionFormItem,
  Inspection,
  InspectionResponse,
  InspectionListFilter,
  InspectionSchedule,
  InspectionSuggestionPartEntry
} from '../models/inspection.model';

@Injectable({
  providedIn: 'root'
})
export class InspectionService {


  constructor(private auth: AuthService) {}

  /**
   * Normalizes API collections where backend may return:
   * - an array
   * - an object map keyed by id
   * - wrappers like { data }, { list }, { content }
   */
  private normalizeListPayload(payload: any): any[] {
    if (Array.isArray(payload)) return payload;
    if (payload == null || typeof payload !== 'object') return [];
    if (Array.isArray(payload.data)) return payload.data;
    if (Array.isArray(payload.list)) return payload.list;
    if (Array.isArray(payload.content)) return payload.content;
    return Object.values(payload);
  }

  // ---------- Inspection Forms (templates) ----------
  getForms(filters?: { status?: string; name?: string }): Promise<InspectionForm[]> {
    return this.auth.queryService('inspection-forms', filters || {}).then((data: any) => {
      return Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    });
  }

  getFormsPage(params?: {
    page?: number;
    size?: number;
    search?: string;
    status?: string;
    startDate?: string;
    endDate?: string;
  }): Promise<{
    content: InspectionForm[];
    totalElements: number;
    totalPages: number;
    size: number;
    number: number;
    numberOfElements: number;
    first: boolean;
    last: boolean;
    empty: boolean;
  }> {
    const payload = {
      page: params?.page ?? 0,
      size: params?.size ?? 10,
      search: params?.search ?? '',
      status: params?.status ?? '',
      startDate: params?.startDate ?? '',
      endDate: params?.endDate ?? ''
    };
    return this.auth.createService('inspection-form/page', payload).then((data: any) => {
      const content = Array.isArray(data?.content) ? data.content : [];
      return {
        content,
        totalElements: Number(data?.totalElements ?? content.length ?? 0),
        totalPages: Number(data?.totalPages ?? 0),
        size: Number(data?.size ?? payload.size),
        number: Number(data?.number ?? payload.page),
        numberOfElements: Number(data?.numberOfElements ?? content.length ?? 0),
        first: !!data?.first,
        last: !!data?.last,
        empty: !!data?.empty
      };
    });
  }

  getActiveForms(filters?: { status?: string; name?: string }): Promise<InspectionForm[]> {
    return this.auth.queryService('inspection-forms/active', filters || {}).then((data: any) => {
      return Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    });
  }

  /** Active inspection forms linked to an asset (incident preventive / scheduled flow). */
  getFormsByAsset(assetId: string): Promise<InspectionForm[]> {
    const id = (assetId ?? '').toString().trim();
    if (!id) return Promise.resolve([]);
    return this.auth.queryService('inspection-form/by-asset/' + encodeURIComponent(id), {}).then((data: any) => {
      if (Array.isArray(data)) return data;
      if (Array.isArray(data?.data)) return data.data;
      return [];
    });
  }

  getForm(formId: string): Promise<any> {
    return this.auth.queryService('inspection-form/' + formId, {}).then((data: any) => data);
  }

  createForm(form: Partial<InspectionForm>): Promise<any> {
    return this.auth.createService('inspection-form', form);
  }

  updateForm(form: Partial<InspectionForm>): Promise<any> {
    return this.auth.updateService('inspection-form', form);
  }

  deleteForm(formId: string): Promise<any> {
    return this.auth.deleteService('inspection-form', formId);
  }

  // ---------- Checklist items (per form) ----------
  getFormItems(formId: string): Promise<InspectionFormItem[]> {
    return this.auth.queryService('inspection-form/' + formId + '/items', {}).then((data: any) => {
      return Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    });
  }

  saveFormItems(formId: string, items: InspectionFormItem[],partId?: string): Promise<any> {
    return this.auth.updateService('inspection-form/' + formId + '/items', { items });
  }

  addFormItem(formId: string, item: Partial<InspectionFormItem>): Promise<any> {
    return this.auth.createService('inspection-form/' + formId + '/items', item);
  }

  updateFormItem(formId: string, itemId: string, item: Partial<InspectionFormItem>): Promise<any> {
    return this.auth.updateService('inspection-form/' + formId + '/items/' + itemId, item);
  }

  deleteFormItem(formId: string, itemId: string): Promise<any> {
    return this.auth.deleteService('inspection-form/' + formId + '/items', itemId);
  }

  // ---------- Inspections (instances) ----------
  getInspections(filters?: InspectionListFilter): Promise<Inspection[]> {
    const f = filters || {};
    const params = new URLSearchParams();
    if (f.formId != null && f.formId !== '') params.set('formId', String(f.formId));
    if (f.status != null) params.set('status', String(f.status));
    if (f.inspectorId != null && f.inspectorId !== '') params.set('inspectorId', String(f.inspectorId));
    if (f.assetId != null && f.assetId !== '') params.set('assetId', String(f.assetId));
    if (f.siteId != null && f.siteId !== '') params.set('siteId', String(f.siteId));
    if (f.auditId != null && f.auditId !== '') params.set('auditId', String(f.auditId));
    if (f.dateFrom != null && f.dateFrom !== '') params.set('dateFrom', String(f.dateFrom));
    if (f.dateTo != null && f.dateTo !== '') params.set('dateTo', String(f.dateTo));
    if (f.due === true) params.set('due', 'true');
    const query = params.toString();
    const path = query ? 'inspections?' + query : 'inspections';
    return this.auth.queryService(path).then((data: any) => {
      return Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    });
  }

  getInspectionsPage(params?: {
    page?: number;
    size?: number;
    search?: string;
    status?: string;
    startDate?: string;
    endDate?: string;
    formId?: string;
    auditId?: string;
    due?: boolean;
  }): Promise<{
    content: Inspection[];
    totalElements: number;
    totalPages: number;
    size: number;
    number: number;
    numberOfElements: number;
    first: boolean;
    last: boolean;
    empty: boolean;
  }> {
    const payload: any = {
      page: params?.page ?? 0,
      size: params?.size ?? 10,
      search: params?.search ?? '',
      status: params?.status ?? '',
      startDate: params?.startDate ?? '',
      endDate: params?.endDate ?? ''

    };
    if (params?.formId) {payload.formId = params.formId;} else{payload.formId = '';}
    if (params?.auditId){payload.auditId = params.auditId;} else{payload.auditId = '';}
    if (params?.due === true){payload.due = true;}else{payload.due = false;}

    return this.auth.createService('inspection/page', payload).then((data: any) => {
      const content = Array.isArray(data?.content) ? data.content : [];
      return {
        content,
        totalElements: Number(data?.totalElements ?? content.length ?? 0),
        totalPages: Number(data?.totalPages ?? 0),
        size: Number(data?.size ?? payload.size),
        number: Number(data?.number ?? payload.page),
        numberOfElements: Number(data?.numberOfElements ?? content.length ?? 0),
        first: !!data?.first,
        last: !!data?.last,
        empty: !!data?.empty
      };
    });
  }

  getInspection(inspectionId: string): Promise<any> {
    return this.auth.queryService('inspection/' + inspectionId, {}).then((data: any) => data);
  }

  /** Incident (ticket) linked to a completed inspection, by inspection id. */
  getIncidentByInspectionId(inspectionId: string): Promise<any> {
    return this.auth.queryService('incident/inspection/' + inspectionId, {}).then((data: any) => data);
  }

  createInspection(inspection: Partial<Inspection>): Promise<any> {
    return this.auth.createService('inspection', inspection);
  }

  /** Create one inspection per form id for a breakdown / manual incident (technician flow). */
  createInspectionsFromIncident(payload: {
    incidentId: string;
    formIds: string[];
  }): Promise<any> {
    return this.auth.createService('inspection/from-incident', payload);
  }

  /**
   * Resolves inspection form ids for POST `inspection/from-incident`:
   * incident row → incident API → forms linked to asset.
   */
  resolveIncidentFormIds(
    incidentId: string,
    assetId?: string,
    source?: { formIds?: string[] | null }
  ): Promise<string[]> {
    const fromSource = this.normalizeFormIdList(source?.formIds);
    if (fromSource.length) {
      return Promise.resolve(fromSource);
    }
    const id = (incidentId ?? '').toString().trim();
    if (!id) {
      return Promise.resolve([]);
    }
    return this.auth
      .queryService('incident/' + encodeURIComponent(id), {})
      .then((data: any) => {
        const payload =
          data?.data != null && typeof data.data === 'object' && !Array.isArray(data.data)
            ? data.data
            : data;
        const fromIncident = this.normalizeFormIdList(payload?.formIds);
        if (fromIncident.length) {
          return fromIncident;
        }
        const aid = (assetId ?? payload?.assetId ?? '').toString().trim();
        if (!aid) {
          return [];
        }
        return this.getFormsByAsset(aid).then((forms) =>
          (forms || [])
            .map((f: any) => (f?.formId ?? f?.id ?? '').toString().trim())
            .filter((formId: string) => !!formId)
        );
      })
      .catch(() => []);
  }

  private normalizeFormIdList(ids: unknown): string[] {
    if (!Array.isArray(ids)) {
      return [];
    }
    return ids
      .map((id) => (id ?? '').toString().trim())
      .filter((id) => !!id);
  }

  createInspectionDraft(inspection: Partial<Inspection>): Promise<any> {
    return this.auth.createService('inspection/draft', inspection);
  }

  updateInspection(inspection: Partial<Inspection>): Promise<any> {
    return this.auth.updateService('inspection', inspection);
  }

  completeInspection(inspectionId: string, payload: any = {}): Promise<any> {
    return this.auth.updateService('inspection/' + inspectionId + '/complete', payload);
  }

  submitInspection(inspectionId: string, payload: any = {}): Promise<any> {
    return this.auth.updateService('inspection/' + inspectionId + '/submit', payload);
  }

  cancelInspection(inspectionId: string): Promise<any> {
    return this.auth.updateService('inspection/' + inspectionId + '/cancel', {});
  }

  setInspectionInProgress(inspectionId: string): Promise<any> {
    return this.auth.updateService('inspection/' + inspectionId + '/inprogress', {});
  }

  deleteInspection(inspectionId: string): Promise<any> {
    return this.auth.deleteService('inspection', inspectionId);
  }

  // ---------- Inspection responses ----------
  getResponses(inspectionId: string): Promise<InspectionResponse[]> {
    return this.auth.queryService('inspection/' + inspectionId + '/responses', {}).then((data: any) => {
      return Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    });
  }

  saveResponses(
    inspectionId: string,
    responses: Partial<InspectionResponse>[],
    common?: { spares?: InspectionSuggestionPartEntry[]; serviceTypeId?: string | string[] }
  ): Promise<any> {
    const payload: any = { responses };
    const hasSpares = !!common?.spares?.length;
    const rawServiceTypeId = common?.serviceTypeId;
    const serviceTypeIds: string[] = Array.isArray(rawServiceTypeId)
      ? rawServiceTypeId.filter((id) => !!String(id ?? '').trim())
      : (rawServiceTypeId ? [rawServiceTypeId] : []);
    if (common && (hasSpares || serviceTypeIds.length > 0)) {
      if (hasSpares) {
        payload.spares = common.spares;
      }
      payload.serviceTypeId = serviceTypeIds;
    }
    return this.auth.updateService('inspection/' + inspectionId + '/responses', payload);
  }

  getAvailableSpares(assetId: string): Promise<any[]> {
    return this.auth.queryService('assetDetails/' + assetId, {}).then((data: any) => {
      const payload = data?.data ?? data;
      return this.normalizeListPayload(payload?.availableSpare);
    });
  }

  /** Spare parts mapped to an asset (GET /asset/spare/{assetId}) — used for inspection suggestion parts dropdown. */
  getAssetSpares(assetId: string): Promise<any[]> {
    return this.auth.queryService('asset/spare/' + assetId, {}).then((data: any) => {
      const payload = data?.data ?? data;
      return this.normalizeListPayload(payload);
    });
  }

  getServiceTypes(): Promise<any[]> {
    return this.auth.queryService('serviceTypes', {}).then((data: any) => {
      if (Array.isArray(data)) return data;
      return Array.isArray(data?.data) ? data.data : [];
    });
  }

  getVendorServicesByAsset(assetId: string): Promise<any[]> {
    return this.auth.queryService('vendor-services/active/' + assetId, {}).then((data: any) => {
      const payload = data?.data ?? data;
      if (payload?.vendorServices != null) return this.normalizeListPayload(payload.vendorServices);
      if (payload?.services != null) return this.normalizeListPayload(payload.services);
      return this.normalizeListPayload(payload);
    });
  }

  // ---------- Phase 2: Inspection schedules ----------
  getSchedules(params?: {
    page?: number;
    size?: number;
    search?: string;
    status?: string;
    startDate?: string;
    endDate?: string;
  }): Promise<{
    content: InspectionSchedule[];
    totalElements: number;
    totalPages: number;
    size: number;
    number: number;
    numberOfElements: number;
    first: boolean;
    last: boolean;
    empty: boolean;
  }> {
    const payload = {
      page: params?.page ?? 0,
      size: params?.size ?? 10,
      search: params?.search ?? '',
      status: params?.status ?? '',
      startDate: params?.startDate ?? '',
      endDate: params?.endDate ?? ''
    };
    return this.auth.createService('inspection-schedules/page', payload).then((data: any) => {
      const content = Array.isArray(data?.content) ? data.content : [];
      return {
        content,
        totalElements: Number(data?.totalElements ?? content.length ?? 0),
        totalPages: Number(data?.totalPages ?? 0),
        size: Number(data?.size ?? payload.size),
        number: Number(data?.number ?? payload.page),
        numberOfElements: Number(data?.numberOfElements ?? content.length ?? 0),
        first: !!data?.first,
        last: !!data?.last,
        empty: !!data?.empty
      };
    });
  }

  createSchedule(schedule: Partial<InspectionSchedule>): Promise<any> {
    return this.auth.createService('inspection-schedule', schedule);
  }

  updateSchedule(schedule: Partial<InspectionSchedule>): Promise<any> {
    return this.auth.updateService('inspection-schedule', schedule);
  }

  deleteSchedule(scheduleId: string): Promise<any> {
    return this.auth.deleteService('inspection-schedule', scheduleId);
  }

  /** Generate inspection instances for due schedules (backend job or API) */
  generateDueInspections(): Promise<any> {
    return this.auth.updateService('inspection-schedules/generate-due', {});
  }
  toggleFormStatus(formId: string): Promise<any> {
    return this.auth.patchService('inspection-form/' + formId + '/toggle-status');
  }

}
