import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AssetStateComponent } from './asset-state.component';

describe('AssetStateComponent', () => {
  let component: AssetStateComponent;
  let fixture: ComponentFixture<AssetStateComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ AssetStateComponent ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(AssetStateComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
