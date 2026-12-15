import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import {
  Component, OnInit, Pipe, PipeTransform, Input, Output, EventEmitter,
  ElementRef, ViewChild, ViewEncapsulation
} from '@angular/core';
import { FormControl, FormGroup, FormBuilder, AbstractControl, ValidationErrors } from '@angular/forms';

import { PaginationInstance } from 'ngx-pagination';
import { NgbModal, ModalDismissReasons, NgbModalConfig } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { DecimalPipe } from '@angular/common';
import { AuthService } from '../../services/auth.service';
import { CommonService } from '../../services';
import { MasterScreen } from '../../data/MasterScreen';
import { ColumnConfig } from '../../data/ColumnConfig';
import { ProjectExcelService } from 'src/app/services/projectexcel.service';
import { appHashHref } from '../../services/app-path.util';


@Component({
  selector: 'app-curdlayout',
  templateUrl: './curdlayout.component.html',
  styleUrls: ['./curdlayout.component.scss'],
  providers: [DecimalPipe],
  exportAs: 'curdLayout',
  encapsulation: ViewEncapsulation.None
})
export class CurdlayoutComponent implements OnInit {

  private readonly notifier: NotifierService;

  searchText: any = '';
  searchValue: any;

  // ── server-side pagination ──────────────────────────────────────────────────
  /** Emits the 1-based page number when the user changes pages */
  @Output() pageChanged = new EventEmitter<number>();
  /** Emits the search string (debounced) when the user types in the search box */
  @Output() searchChanged = new EventEmitter<string>();
  /** Total records count from the server – drives the pagination control */
  @Input() totalItems: number = 0;
  /** When true the component delegates paging/search to the parent via outputs */
  @Input() serverSide: boolean = false;

  private _searchDebounce: any;
  // ───────────────────────────────────────────────────────────────────────────

  constructor(notifierService: NotifierService, private lang: LangService,
    private route: ActivatedRoute, public formBuilder: FormBuilder,
    elementRef: ElementRef, public auth: AuthService, private excel: ProjectExcelService,
    public commonService: CommonService, private modalService: NgbModal,
    config: NgbModalConfig, private pipe: DecimalPipe) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      lang.changeLang(l || 'en');
    });
    config.backdrop = 'static';
    config.keyboard = false;
  }

  public myModal: any;

  public maxSize: number = 5;
  public directionLinks: boolean = true;
  public autoHide: boolean = false;
  public _map: any;
  public row: any = {};
  closeResult!: string;

  @Input() rowData: any = [];
  @Input() masterScreen!: MasterScreen;
  @Input() columnConfig!: ColumnConfig[];
  @Input() new!: Function;
  @Input() save!: Function;
  @Input() setData!: Function;
  @Input() view!: Function;
  @Input() query!: Function;
  @Input() update!: Function;
  @Input() delete!: Function;
  @Input() uploadFile!: Function;
  @Input() downloadFile!: Function;
  @Input() clear!: Function;
  @Input() reset!: Function;
  @Input() form!: FormGroup;
  @Input() useDropdownActions: boolean = false;
  @Input() showBackToCategory: boolean = false;
  @Input('show-modal') showModal!: boolean;
  @Input('modal-backdrop') modalBackdrop!: boolean;
  @Input() class!: Object;

  username!: String;
  screensData = [];
  deletedMessage!: String;
  deleteMessageEnable!: boolean;
  closeBtnEnable: boolean = false;
  btnEnable: boolean = true;
  headerText = 'Create';
  saveCloseBtn: boolean = true;
  user: any;

  langRoute = 'en';

  hashHref(route: string): string {
    return appHashHref(route);
  }

  ngOnInit(): void {
    this.columnConfig = this.masterScreen?.columnConfig ?? [];
    if (this.auth.get_loginstatus()) {
      const d = localStorage.getItem('astarax_user');
      if (d !== null) {
        try {
          this.user = JSON.parse(d);
          this.username = this.user['email'];
        } catch (_) { }
      }
    }
    // sync totalItems into pagination config on init
    if (this.totalItems) {
      this.config.totalItems = this.totalItems;
    }
    if (typeof this.query === 'function') {
      this.query(this);
    }
    this.queryUser();
  }

  /** Called by Angular when bound @Input values change */
  ngOnChanges(): void {
    if (this.serverSide && this.totalItems != null) {
      this.config.totalItems = this.totalItems;
    }
  }

  // ── Search ──────────────────────────────────────────────────────────────────

  onSearchKeyup(): void {
    this.config.currentPage = 1;
    if (this.serverSide) {
      clearTimeout(this._searchDebounce);
      this._searchDebounce = setTimeout(() => {
        this.searchChanged.emit(this.searchText ?? '');
      }, 300);
    }
  }

  // ── Helpers ─────────────────────────────────────────────────────────────────

  removeDuplicates(myArray: any, Prop: any) {
    return myArray.filter((obj: any, pos: any, arr: any) => {
      return arr.map((mapObj: { [x: string]: any; }) => mapObj[Prop]).indexOf(obj[Prop]) === pos;
    });
  }

  userData: any;
  removeDuplicatesArrayById: any = {};
  removeDuplicatesArrayByName: any = {};
  public filterData: any = {};

  public queryUser(): void {
    this.auth.queryService("users", {}).then((data: any) => {
      this.userData = data;
      this.removeDuplicatesArrayById = this.removeDuplicates(this.userData, "roleName");
    }).catch((err: any) => {
      console.log(err);
    });
  }

  onSorted(event: { sortColumn: string; sortDirection: string; isNumeric: boolean; }) { }

  onRefresh(): void {
    if (typeof this.query === 'function') {
      this.query(this);
    }
  }

  reload() { }

  p: number = 1;
  myEvent(event: any, name: any) { }

  fileChange(event: any) {
    this.uploadFile(event.target.files[0]);
  }

  downloadFormat() {
    this.excel.generateExcelFormasters(this.masterScreen);
  }

  dataList: Array<any> = [];
  downloadAsExcel(): void {
    if (this.columnConfig?.length > 0 && this.masterScreen) {
      const headers: Array<string> = [];
      this.columnConfig.forEach((res: ColumnConfig) => {
        if (!headers.includes(res.columnKey)) {
          headers.push(res.columnKey);
        }
      });
      this.excel.downloadAsExcel(this.masterScreen.id, this.masterScreen.id, headers, this.rowData);
    }
  }

  data = [];
  get actionsMenuId(): string {
    const screenId = this.masterScreen?.id ?? 'curdlayout';
    return `${screenId}-actions-menu`;
  }

  /** Client-side search filter (used only when serverSide = false) */
  search(text: string) {
    this.config.currentPage = 1;
    let d = this.commonService.getRowData().filter((row: { [x: string]: any; }) => {
      const term = text.toLowerCase();
      let _temp = false;
      this.columnConfig.forEach(column => {
        const element = row[column['columnKey']];
        if (element != null) {
          let b = element.toString().toLowerCase().includes(term);
          if (b) { _temp = true; }
        }
      });
      return _temp;
    });
    return d;
  }

  // ── Save / Update / Delete ───────────────────────────────────────────────────

  preSave(): void {
    const mode = this.commonService?.getScreenMode?.()?.toString?.();
    if (mode === 'NEW' && typeof this.save === 'function') {
      this.save(this.form, this);
    } else if (mode === 'UPDATE' && typeof this.update === 'function') {
      this.update(this.row, this.form, this);
    } else if (mode === 'VIEW') {
      this.modalService.dismissAll(this.myModal);
    }
  }

  closeModal(data: any) {
    let res = data;
    if (res.code != null && res.code != undefined) {
      if (res.code == '1111') {
        this.notifier.notify('error', '' + res.message + '');
      } else {
        this.modalService.dismissAll(this.myModal);
        this.notifier.notify('success', '' + res.message + '');
      }
    }
  }

  closeDeleteModal() {
    this.modalService.dismissAll(this.myModal);
  }

  preView(row: any): void {
    if (!this.form) return;
    Object.keys(this.form.controls).forEach(key => {
      this.form.get(key)?.disable();
    });
    if (this.commonService?.setScreenMode) {
      this.commonService.setScreenMode('VIEW');
    }
    if (typeof this.view === 'function') {
      this.view(row, this.form);
    }
    Object.keys(this.form.controls).forEach(field => {
      const control = this.form.get(field);
      if (control instanceof FormControl) {
        control.markAsUntouched({ onlySelf: true });
      }
    });
  }

  preUpdate(row: any): void {
    if (!this.form) return;
    Object.keys(this.form.controls).forEach(key => {
      this.form.get(key)?.enable();
    });
    if (this.commonService?.setScreenMode) {
      this.commonService.setScreenMode('UPDATE');
    }
    this.row = row;
    if (typeof this.setData === 'function') {
      this.setData(row, this.form, this);
    }
    Object.keys(this.form.controls).forEach(field => {
      const control = this.form.get(field);
      if (control instanceof FormControl) {
        control.markAsUntouched({ onlySelf: true });
      }
    });
  }

  setDeletedRecord(row: any) {
    this.row = row;
    this.deleteMessageEnable = false;
    this.deletedMessage = '';
    this.btnEnable = true;
    this.closeBtnEnable = false;
  }

  preDelete(): void {
    if (typeof this.delete === 'function') {
      this.delete(this.row);
    }
    this.modalService.dismissAll(this.myModal);
    this.deleteMessageEnable = false;
    this.deletedMessage = '';
    this.btnEnable = true;
    this.closeBtnEnable = false;
  }

  openDelete(content: any, row: any) {
    this.setDeletedRecord(row);
    const d: any = { ariaLabelledBy: 'modal-basic-title', size: 'sm' };
    this.modalService.open(content, d).result.then(() => { }, () => { });
  }

  openUpdate(content: any, row: any) {
    this.headerText = 'Edit';
    this.saveCloseBtn = true;
    let s = this.masterScreen.size;
    let d: any = { ariaLabelledBy: 'modal-basic-title', size: s || 'md' };
    this.modalService.open(content, d).result.then(() => { }, () => { });
    this.preUpdate(row);
  }

  openView(content: any, row: any) {
    this.headerText = 'View';
    this.saveCloseBtn = false;
    this.preView(row);
    let s = this.masterScreen.size;
    let d: any = { ariaLabelledBy: 'modal-basic-title', size: s || 'md' };
    this.modalService.open(content, d).result.then(() => { }, () => { });
  }

  handleRowDoubleClick(row: any): void {
    if (this.view && typeof this.view === 'function') {
      this.handleViewClick(row);
    }
  }

  handleViewClick(row: any): void {
    if (this.view && typeof this.view === 'function') {
      this.view(row, this.form);
    }
  }

  getBadgeClass(value: any): string {
    if (value == null || value === '') return 'curdlayout-badge-default';
    const v = String(value).toLowerCase().replace(/\s+/g, '-').replace(/[^a-z0-9-_]/g, '');
    return v ? 'curdlayout-badge-' + v : 'curdlayout-badge-default';
  }

  openNew(content: any) {
    this.headerText = 'Add New';
    let s = this.masterScreen.size;
    let d: any = { ariaLabelledBy: 'modal-basic-title', size: s || 'md' };
    this.saveCloseBtn = true;
    this.modalService.open(content, d).result.then(() => { }, () => { });
    this.addNew();
  }

  private getDismissReason(reason: any): string {
    if (reason === ModalDismissReasons.ESC) {
      return 'by pressing ESC';
    } else if (reason === ModalDismissReasons.BACKDROP_CLICK) {
      return 'by clicking on a backdrop';
    } else {
      return `with: ${reason}`;
    }
  }

  addNew(): void {
    if (!this.form) return;
    this.form.reset();
    Object.keys(this.form.controls).forEach(key => {
      this.form.get(key)?.enable();
    });
    if (this.commonService?.setScreenMode) {
      this.commonService.setScreenMode('NEW');
    }
    if (typeof this.new === 'function') {
      this.new(this.form, this);
    }
  }

  // ── Pagination ───────────────────────────────────────────────────────────────

  public config: PaginationInstance = {
    id: 'advanced',
    itemsPerPage: 10,
    currentPage: 1,
    totalItems: 0
  };

  public labels: any = {
    previousLabel: 'Previous',
    nextLabel: 'Next',
    screenReaderPaginationLabel: 'Pagination',
    screenReaderPageLabel: 'page',
    screenReaderCurrentLabel: `You're on page`
  };

  onPageChange(number: number) {
    this.config.currentPage = number;
    if (this.serverSide) {
      this.pageChanged.emit(number);
    }
  }

  /** Effective total used to decide whether to show the pagination footer */
  get effectiveTotal(): number {
    return this.serverSide ? (this.totalItems ?? 0) : (this.rowData?.length ?? 0);
  }
}

// ── Pipes & Validators ───────────────────────────────────────────────────────

@Pipe({ name: 'keys' })
export class KeysPipe implements PipeTransform {
  transform(value: Date, args: string[]): any {
    let keys: never[] = [];
    return keys;
  }
}

export class SpaceValidator {
  static cannotContainSpace(control: AbstractControl): ValidationErrors | null {
    if (control.value != null && (control.value as string).indexOf('  ') >= 0) {
      return { cannotContainSpace: true };
    }
    return null;
  }
}

export class SingleSpaceValidator {
  static cannotContainSpace(control: AbstractControl): ValidationErrors | null {
    if (control.value != null && (control.value as string).indexOf(' ') >= 0) {
      return { cannotContainSpace: true };
    }
    return null;
  }
}
