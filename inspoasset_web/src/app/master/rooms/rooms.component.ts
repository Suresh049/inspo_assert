import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { ColumnConfig } from '../../../app/data/ColumnConfig';
import { MasterScreen } from '../../../app/data/MasterScreen';
import { Permission } from '../../../app/data/Permission';
import { AuthService } from '../../../app/services/auth.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';

@Component({
  selector: 'app-rooms',
  templateUrl: './rooms.component.html',
  styleUrls: ['./rooms.component.css']
})
export class RoomsComponent {
superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
   public useDropdownActions = true;
  public roomsform!: FormGroup;
  public username!: string;
  readonly roomNameMaxLength = VALIDATION.LEN_100;
  public qryList = [];
    // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService  ,private lang: LangService, private route:ActivatedRoute, private auth: AuthService) {
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'Building.B-104', columnKey: 'roomId', dataType: 'String'},
      { columnName: 'Building.B-103', columnKey: 'buildingName', dataType: 'String'},
      { columnName: 'Building.B-105', columnKey: 'roomName', dataType: 'String' }]

      this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = false;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'room';
    this.masterScreen.name = 'Building.B-106';
    this.masterScreen.description = 'Enter the data about your new room in the fields below and we will add it to your list.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*BUILDING ID", "BUILDING NAME", "*ROOM NAME"];
  }

 // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /state/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<State> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('room/page', payload)
      .then((data: any) => {
        this.rowData      = data.content       ?? [];
        this.totalRecords = data.totalElements ?? 0;
        // Keep curdlayout's pagination-controls in sync with the real server total
        if (this.superClass) {
          this.superClass.config.totalItems = this.totalRecords;
        }
      })
      .catch((err: any) => {
        console.log(err);
      });
  }

  /**
   * Entry point called by curdlayout on init via [query] binding.
   * Uses queryHandler (arrow fn) so `this` is always the component.
   */
  public query(superClass?: any): void {
    if (superClass) this.superClass = superClass;
    this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
  }

  /** Handles (pageChanged) output from curdlayout. */
  public onPageChange(page: number): void {
    this.currentPage = page;
    this.loadPage(page, this.pageSize, this.searchTerm);
  }

  /** Handles (searchChanged) output from curdlayout (already debounced inside curdlayout). */
  public onSearch(term: string): void {
    this.searchTerm  = term;
    this.currentPage = 1;
    this.loadPage(1, this.pageSize, term);
  }

  // ── Handler arrow functions (preserve `this` when passed as @Input callbacks) ──

  /**
   * WHY arrow functions:
   * Angular passes these as plain function references to curdlayout via @Input.
   * Without arrow functions, `this` inside save/update/query would be the
   * curdlayout instance, not StateComponent, breaking all service calls.
   */
  saveHandler   = (form: any, e: any)           => this.save(form, e);
  updateHandler = (row: any, form: any, e: any) => this.update(row, form, e);
  queryHandler  = (superClass: any)             => this.query(superClass);
  deleteHandler = (row: any)                    => this.delete(row);
  newHandler    = (form: any)                   => this.new(form);
  viewHandler   = (row: any, form: any)         => this.view(row, form);
  setDataHandler= (row: any, form: any)         => this.setData(row, form);


  ngOnInit() {
    this.getbuildings();
    this.fromValidation();
    if (this.auth.get_loginstatus()) {

    }
  }

  public fromValidation(): void {
    this.roomsform = this.formBuilder.group({
      roomId: [null],
      buildingId: ['', [AppValidators.required()]],
      roomName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
    });
  }

  // public query(): void {
  //   this.auth.queryService("rooms", {}).then((data:any) => {
  //     this.rowData = data;
  //   }).catch((err) => {
  //     console.log(err);
  //   });
  // }

  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"];
    if (!supportedTypes.includes(file.type)) {
      this.notify.notify("error", "upload only .xlsx file!");
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append("file", file);
      const res: any = await this.auth.uploadAsset("room/fileReader/0", formData);
      if (res?.code === "0000") {
        this.notify.notify("success", res?.message || "File uploaded successfully.");
       // this.query();
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify("error", res?.message || "Failed to upload file.");
      }
    } catch (err) {
      console.log(err);
      this.notify.notify("error", "Failed to upload file.");
    } finally {
      this.auth.closeSpinner();
    }
  }

  public save(form: any, e: any): void {
    const pro = form.value;
    const value: string = (form.value['roomName'] ?? '').toString().trim();
    pro.roomName = value;
    if (form != null && form.valid) {
      if (this.isDuplicateRoomName(value, pro?.buildingId)) {
        this.notify.notify('error', 'Room Name already exists for this building.');
        return;
      }

      this.auth.createService("room", pro).then((data:any) => {

        let res = data;
          if(res){
            if (res.code == "0000" || res.code === undefined) {
              this.notify.notify('success', res?.message || 'Room created successfully.');
              e.closeModal(data);
             // this.query();
              this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
            } else {
              this.notify.notify('error', res?.message || 'Unable to create room.');
            }
          }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create room.');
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


  public update(row: any, form: any, e: any): void {
    const value: string = (form.value['roomName'] ?? '').toString().trim();
    row.roomName = value;
    row.buildingId = form.value['buildingId'];
      if (form != null && form.valid) {
      if (this.isDuplicateRoomName(value, row?.buildingId, row?.roomId)) {
        this.notify.notify('error', 'Room Name already exists for this building.');
        return;
      }

      this.auth.updateService("room", row).then((data:any) => {
        if (data && (data.code === "0000" || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Room updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchRoomRowFromResponse(row?.roomId, data.data);
          }
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update room.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update room.');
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


  public delete(row: any): void {
    this.auth.openSpinner();
    this.auth.deleteService("room", row.roomId).then((data:any) => {
      this.auth.closeSpinner();
     // this.query();
      this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      if (data?.code == "0000") {
        this.notify.notify('success', data?.message || 'Deleted Successfully');
      } else if (data?.code == "1111") {
        this.notify.notify('error', data?.message || 'Unable to delete record');
      } else {
        this.notify.notify('error', data?.message || 'Unable to delete record');
      }
    }).catch((err) => {
      this.auth.closeSpinner();
    //  this.query();
     this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      console.log(err);
      this.notify.notify('error', 'Failed to delete room.');
    });
  }



  /**
   *
   * @param row
   * @param form
   */
  public setData(row: any, form: any): void {
    form.patchValue(row);

  }



  view(row: any, form: any) {
    form.patchValue(row);

  }


  new(form: any) {
    this.qryList = [];
  }

  buildings :any
  getbuildings() {
    this.auth.queryService("buildings", {}).then((data: any) => {
      this.buildings = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  getError(controlName: string, label?: string): string {
    const control = this.roomsform.get(controlName);
    if (controlName === 'roomName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Room Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  private isDuplicateRoomName(roomName: string, buildingId: any, currentRoomId?: any): boolean {
    const normalizedName = (roomName ?? '').toString().trim().toLowerCase();
    const normalizedBuildingId = String(buildingId ?? '');
    return this.rowData.some((room: any) => {
      const sameId = currentRoomId != null && String(room?.roomId) === String(currentRoomId);
      if (sameId) {
        return false;
      }
      const existingBuildingId = String(room?.buildingId ?? '');
      const existingName = (room?.roomName ?? '').toString().trim().toLowerCase();
      return existingBuildingId === normalizedBuildingId && existingName === normalizedName;
    });
  }

  private patchRoomRowFromResponse(roomId: any, serverData: Record<string, unknown>): void {
    if (roomId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(roomId);
    const idx = this.rowData.findIndex((r: any) => String(r?.roomId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}
