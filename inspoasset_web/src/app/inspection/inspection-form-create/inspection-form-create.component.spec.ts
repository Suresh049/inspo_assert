import { ComponentFixture, TestBed } from '@angular/core/testing';

import { InspectionFormCreateComponent } from './inspection-form-create.component';

describe('InspectionFormCreateComponent', () => {
  let component: InspectionFormCreateComponent;
  let fixture: ComponentFixture<InspectionFormCreateComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ InspectionFormCreateComponent ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(InspectionFormCreateComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
