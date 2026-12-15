import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { CurdlayoutComponent } from './curdlayout.component';

describe('CurdlayoutComponent', () => {
  let component: CurdlayoutComponent;
  let fixture: ComponentFixture<CurdlayoutComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ CurdlayoutComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(CurdlayoutComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
