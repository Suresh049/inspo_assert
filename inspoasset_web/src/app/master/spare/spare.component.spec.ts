import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { TranslateModule } from '@ngx-translate/core';
import { NotifierService } from 'angular-notifier';

import { SpareComponent } from './spare.component';
import { AuthService } from 'src/app/services/auth.service';

describe('SpareComponent', () => {
  let component: SpareComponent;
  let fixture: ComponentFixture<SpareComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormsModule, ReactiveFormsModule, TranslateModule.forRoot()],
      declarations: [SpareComponent],
      providers: [
        { provide: AuthService, useValue: { queryService: () => Promise.resolve({}), createService: () => Promise.resolve({ content: [], totalElements: 0 }) } },
        { provide: NotifierService, useValue: { notify: () => {} } },
        { provide: NgbModal, useValue: { open: () => ({}), dismissAll: () => {} } }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(SpareComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
