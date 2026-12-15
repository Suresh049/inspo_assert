import { ComponentFixture, TestBed } from '@angular/core/testing';
import { QcConfigComponent } from './qc-config.component';

describe('QcConfigComponent', () => {
  let component: QcConfigComponent;
  let fixture: ComponentFixture<QcConfigComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [QcConfigComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(QcConfigComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
