import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { TranslateModule } from '@ngx-translate/core';
import { NotifierService } from 'angular-notifier';
import { of } from 'rxjs';

import { IncidentComponent } from './incident.component';
import { AuthService } from '../services/auth.service';
import { LangService } from '../lang.service';

describe('IncidentComponent', () => {
  let component: IncidentComponent;
  let fixture: ComponentFixture<IncidentComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormsModule, ReactiveFormsModule, TranslateModule.forRoot()],
      declarations: [IncidentComponent],
      providers: [
        {
          provide: AuthService,
          useValue: {
            get_loginstatus: () => false,
            queryService: () => Promise.resolve({}),
            createService: () => Promise.resolve({ content: [], totalElements: 0 }),
            updateService: () => Promise.resolve({}),
            deleteService: () => Promise.resolve({ code: '0000' }),
            UPLOAD: () => Promise.resolve({ code: '0000' })
          }
        },
        { provide: NotifierService, useValue: { notify: () => {} } },
        { provide: LangService, useValue: { changeLang: () => {}, getLanguage: () => 'en' } },
        { provide: ActivatedRoute, useValue: { params: of({ language: 'en' }), snapshot: { params: { language: 'en' } } } },
        { provide: Router, useValue: { navigate: () => {} } },
        { provide: NgbModal, useValue: { open: () => ({}), dismissAll: () => {} } }
      ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(IncidentComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
