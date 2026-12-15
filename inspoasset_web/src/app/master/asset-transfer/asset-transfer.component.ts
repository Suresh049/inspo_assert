import { ActivatedRoute } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, ElementRef, ViewChild, OnInit, ChangeDetectorRef } from '@angular/core';
import { AbstractControl, FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ColumnConfig } from '../../data/ColumnConfig';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';
import { NotifierService } from 'angular-notifier';
@Component({
  selector: 'app-asset-transfer',
  templateUrl: './asset-transfer.component.html',
  styleUrls: ['./asset-transfer.component.scss']
})
export class AssetTransferComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public useDropdownActions = true;
  public assetTransferForm!: FormGroup;
  public user = new User();
  public username!: string;
  superClass!: CurdlayoutComponent;
  roleId = null;
  isSaveButtonClick = false;

          // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  submitFlag=false;
  constructor(private formBuilder: FormBuilder, private auth: AuthService, private notifier: NotifierService, private lang: LangService, private route: ActivatedRoute, private routes: Router, elementRef: ElementRef, private cdr: ChangeDetectorRef) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.columnConfig = [
      // { columnName: "Id", columnKey: 'id', dataType: 'String' },
      // { columnName: 'AssetTransfer.AT-100', columnKey: 'organization', dataType: 'String' },
      { columnName: 'AssetTransfer.AT-108', columnKey: 'assetId', dataType: 'String' },
      { columnName: 'AssetTransfer.AT-109', columnKey: 'assetName', dataType: 'String' },
      { columnName: 'AssetTransfer.AT-101', columnKey: 'branchFrom', dataType: 'String' },
      { columnName: 'AssetTransfer.AT-102', columnKey: 'branchTo', dataType: 'String' },
    ];


    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = false;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Asset Transfer';
    this.masterScreen.name = 'AssetTransfer.AT-103';
    this.masterScreen.description = 'Configure and track asset transfer workflows.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.size = 'lg';
    this.masterScreen.header = ["*ASSET ID", "ASSET NAME", "*SITE TRANSFER FROM", "*SITE TRANSFER TO"];

    // Curdlayout invokes callbacks as plain functions, so preserve component context.
    this.new = this.new.bind(this);
    this.save = this.save.bind(this);
    this.update = this.update.bind(this);
    this.delete = this.delete.bind(this);
    this.setData = this.setData.bind(this);
    this.query = this.query.bind(this);
    this.view = this.view.bind(this);
  }

  ngOnInit(): void {

    this.fromValidation();
    this.queryAssets();
    this.queryBranch();
    this.querySites();
    if (this.auth.get_loginstatus() ) {
      let d = localStorage.getItem('user');
      if (d != null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
  }

  public fromValidation(): void {
    this.assetTransferForm = this.formBuilder.group({
      transferId: [null],
      branchFrom: [''],
      branchTo: [''],
      siteId: ['', [Validators.required]],
      assetIds: [[], [this.requireAtLeastOneAssetValidator]],
    });
  }

  private requireAtLeastOneAssetValidator(control: AbstractControl): { [key: string]: any } | null {
    const value = control.value;
    return Array.isArray(value) && value.length > 0 ? null : { required: true };
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('transfer/page', payload)
      .then((data: any) => {
        this.rowData      = data.content       ?? [];
        this.totalRecords = data.totalElements ?? 0;
        // Push the total into curdlayout so pagination-controls renders correctly
        if (this.superClass) {
          this.superClass.config.totalItems = this.totalRecords;
        }
      })
      .catch((err: any) => {
        console.log(err);
      });
  }

  /** Called by curdlayout on init (via [query] binding). */
  public query(superClass?: any): void {
    if (superClass) this.superClass = superClass;
    this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
  }

  /** Called when the user changes pages in curdlayout (pageChanged output). */
  public onPageChange(page: number): void {
    this.currentPage = page;
    this.loadPage(page, this.pageSize, this.searchTerm);
  }

  /** Called when the user types in the search box (searchChanged output, already debounced). */
  public onSearch(term: string): void {
    this.searchTerm  = term;
    this.currentPage = 1;
    this.loadPage(1, this.pageSize, term);
  }

  // ── Handler wrappers ─────────────────────────────────────────────────────────

  /** Wrappers so curdlayout invokes with country component as "this". */
  saveHandler   = (form: any, e: any)              => this.save(form, e);
  updateHandler = (row: any, form: any, e: any)    => this.update(row, form, e);
  queryHandler  = (superClass: any)                => this.query(superClass);

    /**
   *
   * @param superClass
   *
   *
   */
    // public query(superClass: any): void {
    //   this.superClass = superClass;
    //   this.auth.queryService("transfers", {}).then((data:any) => {
    //     this.rowData = data;
    //     this.superClass.reload();
    //   }).catch((err) => {
    //     console.log(err);
    //   });
    // }

    assets = [];
  assetSearchText = '';
  selectedAssetIds = new Set<string>();

  get filteredAssets(): any[] {
    const q = (this.assetSearchText || '').trim().toLowerCase();
    if (!q) return this.assets;
    return this.assets.filter(
      (a: any) =>
        (a?.assetId ?? '').toLowerCase().includes(q) ||
        (a?.assetName ?? '').toLowerCase().includes(q) ||
        (a?.manufacturer ?? '').toLowerCase().includes(q) ||
        (a?.model ?? '').toLowerCase().includes(q) ||
        (a?.site ?? '').toLowerCase().includes(q)
    );
  }

  get selectedCount(): number {
    return this.selectedAssetIds.size;
  }

  get allFilteredSelected(): boolean {
    const filtered = this.filteredAssets;
    return filtered.length > 0 && filtered.every((a: any) =>
      this.selectedAssetIds.has(a?.assetId ?? '')
    );
  }

  get someFilteredSelected(): boolean {
    const filtered = this.filteredAssets;
    if (filtered.length === 0) return false;
    const selected = filtered.filter((a: any) => this.selectedAssetIds.has(a?.assetId ?? ''));
    return selected.length > 0 && selected.length < filtered.length;
  }

  toggleAllFiltered(): void {
    const filtered = this.filteredAssets;
    if (filtered.length === 0) return;
    const allSelected = filtered.every((a: any) =>
      this.selectedAssetIds.has(a?.assetId ?? '')
    );
    if (allSelected) {
      filtered.forEach((a: any) => this.selectedAssetIds.delete(a?.assetId ?? ''));
    } else {
      filtered.forEach((a: any) => this.selectedAssetIds.add(a?.assetId ?? ''));
    }
    this.selectedAssetIds = new Set(this.selectedAssetIds);
    this.syncSelectedAssetIdsToForm();
    this.cdr.detectChanges();
  }

  toggleAssetSelection(asset: any): void {
    const id = asset?.assetId ?? '';
    if (this.selectedAssetIds.has(id)) {
      this.selectedAssetIds.delete(id);
    } else {
      this.selectedAssetIds.add(id);
    }
    this.selectedAssetIds = new Set(this.selectedAssetIds);
    this.syncSelectedAssetIdsToForm();
    this.cdr.detectChanges();
  }

  isAssetSelected(asset: any): boolean {
    return this.selectedAssetIds.has(asset?.assetId ?? '');
  }

  private syncSelectedAssetIdsToForm(): void {
    const assetIdsControl = this.assetTransferForm?.get('assetIds');
    if (!assetIdsControl) return;
    assetIdsControl.setValue(Array.from(this.selectedAssetIds));
    assetIdsControl.updateValueAndValidity({ emitEvent: false });
  }

  public queryAssets(): void {
      this.auth.queryService("assets", {}).then((data:any) => {
        this.assets = data;
      }).catch((err) => {
        console.log(err);
      });
    }
    branchs = [];
    sites: any[] = [];

    public queryBranch(): void {
      this.auth.queryService("branchs", {}).then((data:any) => {
        this.branchs = data;
      }).catch((err) => {
        console.log(err);
      });
    }

    public querySites(): void {
      this.auth.queryService("sites", {}).then((data: any) => {
        this.sites = Array.isArray(data) ? data : [];
      }).catch((err) => {
        console.log(err);
        this.sites = [];
      });
    }

    public uploadFile = async (file: File): Promise<void> => {
      this.auth.openSpinner();
      const supportedTypes: string[] = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"];
      if (!supportedTypes.includes(file.type)) {
        this.notifier.notify("error", "upload only .xlsx file!");
        this.auth.closeSpinner();
        return;
      }
      try {
        const formData = new FormData();
        formData.append("file", file);
        const res: any = await this.auth.uploadAsset("assetTransfer/fileReader/0", formData);
        if (res?.code === "0000") {
          this.notifier.notify("success", res?.message || "File uploaded successfully.");
          //this.query(this.superClass);
           this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notifier.notify("error", res?.message || "Failed to upload file.");
        }
      } catch (err) {
        console.log(err);
        this.notifier.notify("error", "Failed to upload file.");
      } finally {
        this.auth.closeSpinner();
      }
    }





      /**
   *
   * @param form
   *
   *
   * @param e
   */
  public save(form: any, e: any): void {
    this.isSaveButtonClick = true;
    const hasSelectedAssets = this.selectedCount > 0;
    const pro = { ...form.value };

    const value: string = form.value['organization'];
    if (value != null) pro.organization = value.trim();
    const siteIdValue = form.value['siteId'];
    if (siteIdValue != null && siteIdValue !== '') {
      pro.siteId = siteIdValue.toString().trim();
    }
    pro.assetIds = Array.from(this.selectedAssetIds);
    if (form != null && form.valid && hasSelectedAssets) {
      this.auth.createService("transfer", pro).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Asset transfer created successfully.');
         // this.query(this.superClass);
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create asset transfer.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create asset transfer.');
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


  /**
    *
    * @param row
    *
    * @param form
    * @param e
    */
  public update(row: any, form: any, e: any): void {

    let value: string = form.value['organization'];
    let valueBranchFrom: string = form.value['branchFrom'];
    let valueBranchTo: string = form.value['branchTo'];
    const siteId = form.value['siteId'];

    row.organization = value?.trim?.();
    row.branchFrom = valueBranchFrom?.trim?.();
    row.branchTo = valueBranchTo?.trim?.();
    if (siteId != null && siteId !== '') row.siteId = siteId.toString().trim();

    if (form != null && form.valid) {

      this.auth.updateService("transfer", row).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Asset transfer updated successfully.');
        //  this.query(this.superClass);
         this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update asset transfer.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update asset transfer.');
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



  /**
   *
   * @param row
   *
   */
  public delete(row: any): void {
    this.auth.deleteService("transfer", row.transferId).then((data:any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notifier.notify('success', data?.message || 'Asset transfer deleted successfully.');
       // this.query(this.superClass);
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify('error', data?.message || 'Unable to delete asset transfer.');
      }
    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete asset transfer.');
    });
  }



  /**
   *
   * @param row
   * @param form
   */
  public setData(row: any, form: any): void {
    form.patchValue(row);
    form.get("transferId").disable();
  }



  view(row: any, form: any) {
    form.patchValue(row);
  }


  new(form: any): void {
    this.isSaveButtonClick = false;
    this.selectedAssetIds = new Set<string>();
    this.assetSearchText = '';
    this.syncSelectedAssetIdsToForm();
    this.querySites();
    this.cdr.detectChanges();
    setTimeout(() => this.cdr.detectChanges(), 0);
  }


  alphaAndNumber(event: any) {
    return /[0-9a-zA-Z ]/i.test(event.key)
  }


  alphaOnly(event: any) {
    return (event.charCode > 64 && event.charCode < 91) || (event.charCode > 96 && event.charCode < 123) || (event.charCode == 32)
  };

}
