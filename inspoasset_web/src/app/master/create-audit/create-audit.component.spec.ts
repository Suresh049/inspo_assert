import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { NotifierService } from 'angular-notifier';
import { of } from 'rxjs';
import { CreateAuditComponent } from './create-audit.component';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';

describe('CreateAuditComponent', () => {
  let component: CreateAuditComponent;
  let fixture: ComponentFixture<CreateAuditComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RouterTestingModule, ReactiveFormsModule],
      declarations: [CreateAuditComponent],
      schemas: [NO_ERRORS_SCHEMA],
      providers: [
        FormBuilder,
        { provide: NotifierService, useValue: { notify: jasmine.createSpy('notify') } },
        {
          provide: AuthService,
          useValue: {
            queryService: () => Promise.resolve({}),
            createService: () => Promise.resolve({ code: '0000' }),
            updateService: () => Promise.resolve({ code: '0000' }),
            openSpinner: () => {},
            closeSpinner: () => {},
          },
        },
        {
          provide: LangService,
          useValue: { getLanguage: () => 'en', changeLang: () => {} },
        },
        {
          provide: ActivatedRoute,
          useValue: { params: of({ language: 'en', auditId: 'add' }) },
        },
      ],
    })
      .overrideComponent(CreateAuditComponent, { set: { template: '', styles: [] } })
      .compileComponents();

    fixture = TestBed.createComponent(CreateAuditComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
