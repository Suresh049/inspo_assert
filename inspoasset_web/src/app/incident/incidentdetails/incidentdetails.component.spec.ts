import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { RouterTestingModule } from '@angular/router/testing';
import { ReactiveFormsModule } from '@angular/forms';

import { IncidentdetailsComponent } from './incidentdetails.component';

describe('IncidentdetailsComponent', () => {
  let component: IncidentdetailsComponent;
  let fixture: ComponentFixture<IncidentdetailsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ IncidentdetailsComponent ],
      imports: [RouterTestingModule, ReactiveFormsModule],
      providers: [
        { provide: NotifierService, useValue: { notify: () => {} } },
        { provide: NgbModal, useValue: { open: () => ({}) } }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(IncidentdetailsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
