import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Status504Component } from './status504.component';

describe('Status504Component', () => {
  let component: Status504Component;
  let fixture: ComponentFixture<Status504Component>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ Status504Component ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(Status504Component);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
