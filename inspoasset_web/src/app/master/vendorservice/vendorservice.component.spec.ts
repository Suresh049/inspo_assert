import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { NgSelectModule } from '@ng-select/ng-select';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { TranslateModule } from '@ngx-translate/core';
import { NotifierService } from 'angular-notifier';

import { VendorserviceComponent } from './vendorservice.component';
import { AuthService } from '../../../app/services/auth.service';

describe('VendorserviceComponent', () => {
  let component: VendorserviceComponent;
  let fixture: ComponentFixture<VendorserviceComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormsModule, ReactiveFormsModule, NgSelectModule, TranslateModule.forRoot()],
      declarations: [VendorserviceComponent],
      providers: [
        {
          provide: AuthService,
          useValue: {
            queryService: () => Promise.resolve({}),
            createService: () => Promise.resolve({ content: [], totalElements: 0 }),
            updateService: () => Promise.resolve({ code: '0000' }),
            deleteService: () => Promise.resolve({ code: '0000' })
          }
        },
        { provide: NotifierService, useValue: { notify: () => {} } },
        { provide: NgbModal, useValue: { open: () => ({}), dismissAll: () => {} } }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(VendorserviceComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
