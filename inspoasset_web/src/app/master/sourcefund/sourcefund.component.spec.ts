import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SourcefundComponent } from './sourcefund.component';

describe('SourcefundComponent', () => {
  let component: SourcefundComponent;
  let fixture: ComponentFixture<SourcefundComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SourcefundComponent ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(SourcefundComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
