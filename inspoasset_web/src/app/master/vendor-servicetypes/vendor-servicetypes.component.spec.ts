import { ComponentFixture, TestBed } from '@angular/core/testing';

import { VendorServicetypesComponent } from './vendor-servicetypes.component';

describe('VendorServicetypesComponent', () => {
  let component: VendorServicetypesComponent;
  let fixture: ComponentFixture<VendorServicetypesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ VendorServicetypesComponent ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(VendorServicetypesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
