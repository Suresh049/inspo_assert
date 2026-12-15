import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ForgetPassConfimationComponent } from './forget-pass-confimation.component';

describe('ForgetPassConfimationComponent', () => {
  let component: ForgetPassConfimationComponent;
  let fixture: ComponentFixture<ForgetPassConfimationComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ForgetPassConfimationComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ForgetPassConfimationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
