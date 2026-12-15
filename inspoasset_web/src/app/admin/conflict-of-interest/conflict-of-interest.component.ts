import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { NgbModal, NgbModalRef } from '@ng-bootstrap/ng-bootstrap';
import { ConflictOfInterestService } from '../../services/conflict-of-interest.service';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { LangService } from '../../lang.service';
import { getFormError } from '../../shared/utils/form-error.util';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import {
  ConflictOfInterest,
  COIDeclarationType,
  COIRelationship,
  COIStatus
} from '../../models/audit-log.model';
import { ProjectExcelService } from '../../services/projectexcel.service';

@Component({
  selector: 'app-conflict-of-interest',
  templateUrl: './conflict-of-interest.component.html',
  styleUrls: ['./conflict-of-interest.component.scss']
})
export class ConflictOfInterestComponent implements OnInit {
  coiForm!: FormGroup;
  declarations: ConflictOfInterest[] = [];
  filteredDeclarations: ConflictOfInterest[] = [];
  selectedDeclaration: ConflictOfInterest | null = null;
  isAdminView: boolean = false;
  showDeclarationForm: boolean = false;
  showReviewForm: boolean = false;
  reviewForm!: FormGroup;
  
  // Filter options
  filterForm!: FormGroup;
  searchText: string = '';
  
  // Pagination
  p: number = 1;
  itemsPerPage: number = 10;

  // Enum arrays for dropdowns
  declarationTypes = Object.values(COIDeclarationType);
  relationships = Object.values(COIRelationship);
  statuses = Object.values(COIStatus);

  // Entity types for selection
  entityTypes: string[] = ['VENDOR', 'CONTRACT', 'ASSET', 'USER'];
  
  // Available entities (loaded dynamically)
  availableEntities: any[] = [];
  selectedEntityType: string = '';
  langRoute: string = 'en';
  isEditMode: boolean = false;
  editingDeclarationId: string | null = null;
  rowToDelete: ConflictOfInterest | null = null;
  deleting: boolean = false;
  /** Reference to the new-declaration modal (closed on submit success). */
  private newDeclarationModalRef: NgbModalRef | null = null;

  readonly descriptionMaxLength = VALIDATION.LEN_500;
  readonly notesMaxLength = VALIDATION.LEN_500;

  constructor(
    private fb: FormBuilder,
    private coiService: ConflictOfInterestService,
    private authService: AuthService,
    private notifier: NotifierService,
    private modalService: NgbModal,
    private lang: LangService,
    private cdr: ChangeDetectorRef,
    private excel: ProjectExcelService
  ) {
    this.initializeForms();
  }

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.checkUserRole();
    this.loadDeclarations();
    this.loadPendingReviews();
  }

  getError(controlName: string, label?: string): string {
    return getFormError(this.coiForm.get(controlName), label);
  }

  /**
   * Initialize forms
   */
  initializeForms(): void {
    this.coiForm = this.fb.group({
      declarationType: ['', Validators.required],
      entityType: ['', Validators.required],
      entityId: [{ value: '', disabled: true }, Validators.required],
      entityName: [''],
      relationship: ['', Validators.required],
      description: [
        '',
        [
          // AppValidators.optionalTrimmedMinLength(10, 'descriptionMinLength'),
          AppValidators.maxLength(VALIDATION.LEN_500)
        ]
      ],
      notes: ['', [AppValidators.maxLength(VALIDATION.LEN_500)]]
    });

    this.reviewForm = this.fb.group({
      status: ['', Validators.required],
      reviewComments: ['', Validators.required]
    });

    this.filterForm = this.fb.group({
      status: [''],
      declarationType: [''],
      entityType: [''],
      startDate: [''],
      endDate: ['']
    });

    // Auto-apply dropdown/date filters immediately and refresh from API.
    this.filterForm.valueChanges.subscribe(() => {
      this.onFilterSelectionChange();
    });

    // Watch entity type changes to load entities
    this.coiForm.get('entityType')?.valueChanges.subscribe(type => {
      this.selectedEntityType = type;
      const entityIdControl = this.coiForm.get('entityId');
      entityIdControl?.setValue('');
      this.coiForm.get('entityName')?.setValue('', { emitEvent: false });
      this.availableEntities = [];
      if (type) {
        entityIdControl?.enable({ emitEvent: false });
        this.loadEntitiesForType(type);
      } else {
        entityIdControl?.disable({ emitEvent: false });
      }
    });

    this.coiForm.get('entityId')?.valueChanges.subscribe((entityId: string) => {
      const selectedEntity = this.availableEntities.find(
        e => e.id === entityId || e[this.getIdField()] === entityId
      );
      this.coiForm.get('entityName')?.setValue(this.getEntityDisplayName(selectedEntity), { emitEvent: false });
    });
  }

  /**
   * Check if user is admin
   */
  checkUserRole(): void {
    try {
      const roleStr = localStorage.getItem('asatrax_role');
      if (roleStr) {
        const role = JSON.parse(roleStr);
        this.isAdminView = role.roleName === 'ADMIN' || role.roleName === 'SUPER_ADMIN';
      }
    } catch (error) {
      console.error('Error checking user role:', error);
    }
  }

  /**
   * Load user's declarations
   */
  loadDeclarations(): void {
    try {
      const userStr = localStorage.getItem('astarax_user') || localStorage.getItem('asatrax_user');
      if (userStr) {
        const user = JSON.parse(userStr);
        this.coiService.getUserConflicts(user.userId).then(conflicts => {
          this.declarations = conflicts;
          this.applyFilters();
        });
      }
    } catch (error) {
      console.error('Error loading declarations:', error);
    }
  }

  /**
   * Load pending reviews (admin only)
   */
  loadPendingReviews(): void {
    if (this.isAdminView) {
      this.coiService.getPendingReviews().then(reviews => {
        // Merge with declarations for admin view
        this.declarations = [...this.declarations, ...reviews];
        this.applyFilters();
      });
    }
  }

  /**
   * Load entities for selected entity type
   */
  loadEntitiesForType(entityType: string, selectedEntityId?: string): void {
    const endpoint = entityType.toLowerCase() + 's';
    this.authService.queryService(endpoint).then((data: any) => {
      this.availableEntities = Array.isArray(data) ? data : [];
      if (selectedEntityId) {
        this.coiForm.get('entityId')?.setValue(selectedEntityId, { emitEvent: false });
      }
    }).catch((error) => {
      console.error('Error loading entities:', error);
      this.availableEntities = [];
    });
  }

  /**
   * Submit COI declaration
   */
  submitDeclaration(): void {
    if (this.coiForm.valid) {
      const formValue = this.coiForm.value;
      const selectedEntity = this.availableEntities.find(e => e.id === formValue.entityId || e[this.getIdField()] === formValue.entityId);
      const selectedEntityName = this.getEntityDisplayName(selectedEntity);
      
      const descriptionTrimmed = (formValue.description ?? '').toString().trim();
      const notesTrimmed = (formValue.notes ?? '').toString().trim();
      const declaration: Partial<ConflictOfInterest> = {
        declarationType: formValue.declarationType,
        entityType: formValue.entityType,
        entityId: formValue.entityId,
        entityName: selectedEntityName || formValue.entityName || '',
        relationship: formValue.relationship,
        description: descriptionTrimmed,
        notes: notesTrimmed
      };
      if (this.isEditMode && this.editingDeclarationId) {
        const currentStatus = this.selectedDeclaration?.status || COIStatus.PENDING;
        const currentReviewComments = this.selectedDeclaration?.reviewComments || '';
        const currentReviewedDate = this.selectedDeclaration?.reviewedDate || new Date().toISOString();
        const currentReviewedBy = this.selectedDeclaration?.reviewedBy || this.getCurrentUserEmail();
        const payload = {
          id: this.editingDeclarationId,
          ...declaration,
          status: currentStatus,
          reviewComments: currentReviewComments,
          reviewedBy: currentReviewedBy,
          reviewedDate: currentReviewedDate,
          notes: notesTrimmed
        };
        this.authService.updateService(`conflict-of-interest/update/${this.editingDeclarationId}`, payload).then((result: any) => {
          if (result && (result.code === '0000' || result.code === undefined)) {
            this.updateDeclarationInTable(result?.data);
            this.resetDeclarationFormState();
            this.newDeclarationModalRef?.close();
            this.newDeclarationModalRef = null;
            this.notifier.notify('success', result?.message || 'Conflict of interest updated successfully');
          } else {
            this.notifier.notify('error', 'Failed to update conflict of interest');
          }
        }).catch(error => {
          this.notifier.notify('error', 'Failed to update conflict of interest');
          console.error('Error:', error);
        });
      } else {
        this.coiService.declareConflict(declaration).then((result: any) => {
          if (result.code == "0000") {
            this.resetDeclarationFormState();
            this.newDeclarationModalRef?.close();
            this.newDeclarationModalRef = null;
            this.notifier.notify('success', result?.message || 'Conflict of interest declared successfully');
            this.loadDeclarations();
          } else {
            this.notifier.notify('error', result?.message || 'Error declaring conflict of interest');
          }
        }).catch(error => {
          const message = error?.message || 'Error declaring conflict of interest';
          this.notifier.notify('error', message);
          console.error('Error:', error);
        });
      }
    } else {
      this.coiForm.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  openEditDeclarationModal(declaration: ConflictOfInterest, template: any): void {
    this.isEditMode = true;
    this.editingDeclarationId = declaration.id || null;
    this.selectedDeclaration = declaration;
    this.selectedEntityType = declaration.entityType || '';
    this.coiForm.reset({
      declarationType: declaration.declarationType || '',
      entityType: declaration.entityType || '',
      entityId: declaration.entityId || '',
      entityName: declaration.entityName || '',
      relationship: declaration.relationship || '',
      description: declaration.description || '',
      notes: declaration.notes || ''
    }, { emitEvent: false });
    this.coiForm.get('entityId')?.enable({ emitEvent: false });
    if (this.selectedEntityType) {
      this.loadEntitiesForType(this.selectedEntityType, declaration.entityId || '');
    }
    this.newDeclarationModalRef = this.modalService.open(template, { size: 'lg' });
    this.newDeclarationModalRef.result.catch(() => {
      this.newDeclarationModalRef = null;
      this.isEditMode = false;
      this.editingDeclarationId = null;
    });
  }

  openDeleteDeclarationModal(declaration: ConflictOfInterest, template: any): void {
    if (!declaration?.id) {
      this.notifier.notify('error', 'Invalid declaration selected for delete');
      return;
    }
    this.rowToDelete = declaration;
    this.modalService.open(template, { ariaLabelledBy: 'coi-delete-modal-title', size: 'sm', backdrop: 'static' });
  }

  deleteDeclaration(): void {
    if (!this.rowToDelete?.id) {
      return;
    }
    this.deleting = true;
    this.authService.deleteService('conflict-of-interest/delete', this.rowToDelete.id).then((result: any) => {
      this.deleting = false;
      if (result && (result.code === '0000' || result.code === undefined)) {
        this.notifier.notify('success', result?.message || 'Conflict of interest deleted successfully');
        this.rowToDelete = null;
        this.modalService.dismissAll();
        this.refreshPage();
      } else {
        this.notifier.notify('error', 'Failed to delete conflict of interest');
      }
    }).catch((error: any) => {
      this.deleting = false;
      this.notifier.notify('error', 'Failed to delete conflict of interest');
      console.error('Error:', error);
    });
  }

  /**
   * Review COI declaration (admin only)
   */
  reviewDeclaration(): void {
    if (this.reviewForm.valid && this.selectedDeclaration) {
      const formValue = this.reviewForm.value;
      
      this.coiService.reviewConflict(
        this.selectedDeclaration.id!,
        formValue.status,
        formValue.reviewComments
      ).then(result => {
        if (result) {
          this.notifier.notify('success', 'Conflict of interest reviewed successfully');
          this.reviewForm.reset();
          this.showReviewForm = false;
          this.selectedDeclaration = null;
          this.loadDeclarations();
          this.loadPendingReviews();
        }
      }).catch(error => {
        this.notifier.notify('error', 'Error reviewing conflict of interest');
        console.error('Error:', error);
      });
    } else {
      this.reviewForm.markAllAsTouched();
    }
  }

  /**
   * Open review form
   */
  openReviewForm(declaration: ConflictOfInterest, template: any): void {
    this.selectedDeclaration = declaration;
    this.reviewForm.patchValue({
      status: declaration.status,
      reviewComments: ''
    });
    this.modalService.open(template, { size: 'lg' });
  }

  /**
   * Open declaration detail modal
   */
  openDeclarationDetail(declaration: ConflictOfInterest, template: any): void {
    this.selectedDeclaration = declaration;
    this.modalService.open(template, { size: 'lg' });
  }

  /**
   * Apply filters
   */
  applyFilters(): void {
    let filtered = [...this.declarations];

    // Search text filter
    if (this.searchText) {
      const search = this.searchText.toLowerCase();
      filtered = filtered.filter(d =>
        d.entityName?.toLowerCase().includes(search) ||
        d.description.toLowerCase().includes(search) ||
        d.userName?.toLowerCase().includes(search)
      );
    }

    // Form filters
    const filterValue = this.filterForm.value;
    if (filterValue.status) {
      filtered = filtered.filter(d => d.status === filterValue.status);
    }
    if (filterValue.declarationType) {
      filtered = filtered.filter(d => d.declarationType === filterValue.declarationType);
    }
    if (filterValue.entityType) {
      filtered = filtered.filter(d => d.entityType === filterValue.entityType);
    }

    this.filteredDeclarations = filtered;
  }

  onFilterSelectionChange(): void {
    this.p = 1;
    this.applyFilters();
    this.refreshPage();
  }

  onSearchBlur(): void {
    this.p = 1;
    this.applyFilters();
    this.refreshPage();
  }

  clearSearch(): void {
    if (!this.searchText) {
      return;
    }
    this.searchText = '';
    this.p = 1;
    this.applyFilters();
    this.refreshPage();
  }

  resetFilters(): void {
    this.searchText = '';
    this.filterForm.reset({
      status: '',
      declarationType: '',
      entityType: '',
      startDate: '',
      endDate: ''
    }, { emitEvent: false });
    this.p = 1;
    this.applyFilters();
    this.refreshPage();
  }

  /**
   * Get ID field based on entity type
   */
  getIdField(): string {
    switch (this.selectedEntityType) {
      case 'VENDOR':
        return 'vendorId';
      case 'ASSET':
        return 'assetId';
      case 'USER':
        return 'userId';
      default:
        return 'id';
    }
  }

  /**
   * Get status badge class
   */
  getStatusClass(status: COIStatus): string {
    switch (status) {
      case COIStatus.PENDING:
        return 'badge-warning';
      case COIStatus.APPROVED:
        return 'badge-success';
      case COIStatus.REJECTED:
        return 'badge-danger';
      case COIStatus.RESOLVED:
        return 'badge-info';
      default:
        return 'badge-secondary';
    }
  }

  /**
   * Open new declaration form in a modal (popup).
   */
  openNewDeclarationModal(template: any): void {
    this.isEditMode = false;
    this.editingDeclarationId = null;
    this.resetDeclarationFormState();
    this.newDeclarationModalRef = this.modalService.open(template, { size: 'lg' });
    this.newDeclarationModalRef.result.catch(() => {
      this.newDeclarationModalRef = null;
    });
  }

  /**
   * Cancel declaration form (e.g. close modal).
   */
  cancelDeclaration(modal?: any): void {
    this.isEditMode = false;
    this.editingDeclarationId = null;
    this.resetDeclarationFormState();
    this.showDeclarationForm = false;
    if (modal) {
      modal.dismiss();
    }
    this.newDeclarationModalRef = null;
  }

  /**
   * Cancel review form
   */
  cancelReview(): void {
    this.reviewForm.reset();
    this.showReviewForm = false;
    this.selectedDeclaration = null;
  }

  /**
   * Close review modal
   */
  closeReviewModal(modal: any): void {
    this.cancelReview();
    modal.close();
  }

  refreshPage(): void {
    this.loadDeclarations();
    this.loadPendingReviews();
  }

  private updateDeclarationInTable(updatedDeclaration: ConflictOfInterest | null | undefined): void {
    if (!updatedDeclaration?.id) {
      return;
    }

    const declarationIndex = this.declarations.findIndex(d => d.id === updatedDeclaration.id);
    if (declarationIndex !== -1) {
      this.declarations[declarationIndex] = {
        ...this.declarations[declarationIndex],
        ...updatedDeclaration
      };
    }

    this.selectedDeclaration = null;
    this.isEditMode = false;
    this.editingDeclarationId = null;
    this.applyFilters();
  }

  private getCurrentUserEmail(): string {
    try {
      const userStr = localStorage.getItem('astarax_user') || localStorage.getItem('asatrax_user');
      if (!userStr) {
        return '';
      }
      const user = JSON.parse(userStr);
      return user?.email || user?.userEmail || '';
    } catch {
      return '';
    }
  }

  private resetDeclarationFormState(): void {
    this.coiForm.reset({
      declarationType: '',
      entityType: '',
      entityId: '',
      entityName: '',
      relationship: '',
      description: '',
      notes: ''
    });
    this.coiForm.get('entityId')?.disable({ emitEvent: false });
    this.availableEntities = [];
    this.selectedEntityType = '';
  }

  private getEntityDisplayName(entity: any): string {
    if (!entity) {
      return '';
    }
    return (
      entity.name ||
      entity.entityName ||
      entity.assetName ||
      entity.contractName ||
      entity.vendorName ||
      entity.userName ||
      entity.fullName ||
      ''
    );
  }

  downloadExcel(): void {
    const headers = [
      'userName',
      'userEmail',
      'declarationType',
      'entityType',
      'entityId',
      'entityName',
      'relationship',
      'description',
      'status',
      'declaredDate',
      'reviewedBy',
      'reviewComments',
      'notes'
    ];
    const rowData = this.filteredDeclarations.map((d: ConflictOfInterest) => ({
      userName: d.userName ?? '',
      userEmail: d.userEmail ?? '',
      declarationType: d.declarationType ?? '',
      entityType: d.entityType ?? '',
      entityId: d.entityId ?? '',
      entityName: d.entityName ?? '',
      relationship: d.relationship ?? '',
      description: d.description ?? '',
      status: d.status ?? '',
      declaredDate: d.declaredDate ? new Date(d.declaredDate).toISOString() : '',
      reviewedBy: d.reviewedBy ?? '',
      reviewComments: d.reviewComments ?? '',
      notes: d.notes ?? ''
    }));
    this.excel.downloadAsExcel('conflict-of-interest', 'Conflict of interest', headers, rowData);
  }
}
