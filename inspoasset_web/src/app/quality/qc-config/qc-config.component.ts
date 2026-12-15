import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { AuthService } from 'src/app/services/auth.service';

export interface Warehouse {
  warehouseCode: string;
  warehouseName: string;
}

export interface QcSetup {
  id?: number;
  clearedWarehouse:    string;
  scrappedWarehouse:   string;
  quarantineWarehouse: string;
  qualityWarehouse:    string;
}

@Component({
  selector: 'app-qc-config',
  templateUrl: './qc-config.component.html',
  styleUrls: ['./qc-config.component.scss']
})
export class QcConfigComponent implements OnInit {

  langRoute = 'en';
  warehouseOptions: Warehouse[] = [];
  configs: QcSetup[] = [];
  editMode  = false;
  selectedId: number | null = null;

  clearedWarehouse    = '';
  scrappedWarehouse   = '';
  quarantineWarehouse = '';
  qualityWarehouse    = '';

  warehouseLoading = false;
  sapError         = '';

  constructor(
    private route: ActivatedRoute,
    private lang: LangService,
    private notify: NotifierService,
    private http: HttpClient,
    private auth: AuthService
  ) {}

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      this.lang.changeLang(l);
      this.langRoute = this.lang.getLanguage();
    });
    this.loadWarehouses();
    this.loadConfigs();
  }

  // ── Computed ──────────────────────────────────────────────────

  get hasExistingConfig(): boolean {
    return this.configs.length > 0;
  }

  get canSave(): boolean {
    return !!(
      this.clearedWarehouse &&
      this.scrappedWarehouse &&
      this.quarantineWarehouse &&
      this.qualityWarehouse
    );
  }

  // ── Load ──────────────────────────────────────────────────────

  loadWarehouses(): void {
    this.auth.queryService('warehouse', {})
      .then((data: any) => {
        this.warehouseOptions = Array.isArray(data) ? data : [];
      })
      .catch(() => {
        this.notify.notify('error', 'Unable to load warehouses');
      });
  }

  loadConfigs(): void {
    this.auth.queryService('qc-setup', {})
      .then((data: any) => {
        this.configs = Array.isArray(data) ? data : [];
      })
      .catch(() => {
        this.notify.notify('error', 'Unable to load QC Setup');
      });
  }

  fetchWarehousesFromSap(): void {
    this.warehouseLoading = true;
    this.sapError         = '';

    this.auth.queryService('warehouse/fetch/sap', {})
      .then((res: any) => {
        this.warehouseLoading = false;

        // ── SAP-level error in response body ──────────────────
        if (res && res.code &&
            res.code !== '0000' &&
            res.code !== '200'  &&
            res.code !== 200) {
          this.sapError = res.message || 'SAP returned an error. Please try again.';
          this.notify.notify('error', this.sapError);
          return;
        }

        // ── Success ───────────────────────────────────────────
        const data = Array.isArray(res) ? res : (res?.data ?? []);
        this.warehouseOptions = data;

        if (this.warehouseOptions.length === 0) {
          this.notify.notify('warning', 'No warehouses returned from SAP');
        } else {
          this.notify.notify('success',
            `${this.warehouseOptions.length} warehouse(s) loaded from SAP`);
          this.loadWarehouses();
        }
      })
      .catch((err: any) => {
        this.warehouseLoading = false;
        const status = err?.status;

        if (status === 0) {
          this.sapError = 'Cannot reach the server. Please check your network connection.';
        } else if (status === 504 || status === 408) {
          this.sapError = 'Request timed out. SAP B1 server may be unreachable.';
        } else {
          this.sapError = err?.error?.message ||
                          err?.message        ||
                          'Failed to load warehouses from SAP.';
        }
        this.notify.notify('error', this.sapError);
      });
  }

  // ── Modal open ────────────────────────────────────────────────

  openAddModal(): void {
    if (this.hasExistingConfig) return;
    this.editMode   = false;
    this.selectedId = null;
    this.resetForm();
    this.showModal();
  }

  openEditModal(row: QcSetup): void {
    this.editMode            = true;
    this.selectedId          = row.id || null;
    this.clearedWarehouse    = row.clearedWarehouse;
    this.scrappedWarehouse   = row.scrappedWarehouse;
    this.quarantineWarehouse = row.quarantineWarehouse;
    this.qualityWarehouse    = row.qualityWarehouse;
    this.showModal();
  }

  // ── Save ──────────────────────────────────────────────────────

  submitForm(): void {
    if (!this.canSave) {
      this.notify.notify('warning', 'Please fill all required fields');
      return;
    }
    if (this.editMode) {
      this.updateConfig();
    } else {
      this.createConfig();
    }
  }

  private createConfig(): void {
    const payload: QcSetup = {
      clearedWarehouse:    this.clearedWarehouse,
      scrappedWarehouse:   this.scrappedWarehouse,
      quarantineWarehouse: this.quarantineWarehouse,
      qualityWarehouse:    this.qualityWarehouse
    };
    this.auth.createService('qc-setup', payload)
      .then(() => {
        this.notify.notify('success', 'QC Setup created successfully');
        this.loadConfigs();
        this.closeModal();
      })
      .catch(() => {
        this.notify.notify('error', 'Failed to create QC Setup');
      });
  }

  private updateConfig(): void {
    const payload: QcSetup = {
      id:                  this.selectedId!,
      clearedWarehouse:    this.clearedWarehouse,
      scrappedWarehouse:   this.scrappedWarehouse,
      quarantineWarehouse: this.quarantineWarehouse,
      qualityWarehouse:    this.qualityWarehouse
    };
    this.auth.updateService('qc-setup', payload)
      .then(() => {
        this.notify.notify('success', 'QC Setup updated successfully');
        this.loadConfigs();
        this.closeModal();
      })
      .catch(() => {
        this.notify.notify('error', 'Failed to update QC Setup');
      });
  }

  // ── Delete ────────────────────────────────────────────────────

  deleteConfig(row: QcSetup): void {
    if (!confirm('Are you sure you want to delete this configuration?')) return;
    this.auth.deleteService('qc-setup', row.id)
      .then(() => {
        this.notify.notify('success', 'QC Setup deleted successfully');
        this.loadConfigs();
      })
      .catch(() => {
        this.notify.notify('error', 'Failed to delete QC Setup');
      });
  }

  // ── Helpers ───────────────────────────────────────────────────

  warehouseLabel(code: string): string {
    const w = this.warehouseOptions.find(x => x.warehouseCode === code);
    return w ? `${w.warehouseCode} - ${w.warehouseName}` : code;
  }

  closeModal(): void {
    this.resetForm();
    this.hideModal();
  }

  private resetForm(): void {
    this.clearedWarehouse    = '';
    this.scrappedWarehouse   = '';
    this.quarantineWarehouse = '';
    this.qualityWarehouse    = '';
  }

  private showModal(): void {
    const modal = document.getElementById('qcConfigModal');
    document.getElementsByTagName('body')[0].classList.add('modal-open');
    modal?.classList.remove('hide');
    modal?.classList.add('show');
  }

  private hideModal(): void {
    const modal = document.getElementById('qcConfigModal');
    document.getElementsByTagName('body')[0].classList.remove('modal-open');
    modal?.classList.remove('show');
    modal?.classList.add('hide');
  }
}
