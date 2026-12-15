import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AssetAuditDetailsComponent } from './asset-audit-details.component';

describe('AssetAuditDetailsComponent', () => {
  let component: AssetAuditDetailsComponent;
  let fixture: ComponentFixture<AssetAuditDetailsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ AssetAuditDetailsComponent ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(AssetAuditDetailsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
