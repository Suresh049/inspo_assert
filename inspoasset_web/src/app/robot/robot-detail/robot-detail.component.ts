import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from '../../lang.service';
import { ROBOT_MOCK_LIST } from '../../data/robot.mock';
import { RobotListItem } from '../../models/robot.model';

@Component({
  selector: 'app-robot-detail',
  templateUrl: './robot-detail.component.html',
  styleUrls: ['./robot-detail.component.scss']
})
export class RobotDetailComponent implements OnInit {
  langRoute = 'en';
  assetId: string | null = null;
  robot: RobotListItem | null = null;

  /** Mock lines until activity API exists */
  readonly mockActivityLines = [
    'Last command: Move to Zone 2',
  ];

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private lang: LangService
  ) {}

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) {
        this.langRoute = l;
        this.lang.changeLang(l);
      }
      this.assetId = params['assetId'] ?? null;
      this.resolveRobot();
    });
  }

  private resolveRobot(): void {
    if (!this.assetId) {
      this.robot = null;
      return;
    }
    this.robot = ROBOT_MOCK_LIST.find((r) => r.assetId === this.assetId) ?? null;
  }

  /** 0–100 for progress bar */
  get batteryPercent(): number {
    const n = this.robot?.batteryLevel;
    if (n == null || Number.isNaN(Number(n))) return 0;
    return Math.min(100, Math.max(0, Math.round(Number(n))));
  }

  get statusLabel(): string {
    return (this.robot?.status || this.robot?.assetState || '—').toString();
  }

  /** Monochrome header pill tone (matches detail theme, not list greens). */
  getStatusTone(): 'active' | 'idle' | 'warn' | 'offline' | 'default' {
    if (!this.robot) return 'default';
    const s = (this.robot.status || this.robot.assetState || '').toString().toLowerCase();
    if (s.includes('active')) return 'active';
    if (s.includes('idle')) return 'idle';
    if (s.includes('maintenance') || s.includes('pending')) return 'warn';
    if (s.includes('offline')) return 'offline';
    return 'default';
  }

  goToFullAsset(): void {
    if (this.assetId) {
      this.router.navigate([`/${this.langRoute}/home/asset-detail`, this.assetId]);
    }
  }

  goToEdit(): void {
    if (this.assetId) {
      this.router.navigate([`/${this.langRoute}/home/asset-edit`, this.assetId]);
    }
  }

  goBack(): void {
    this.router.navigate([`/${this.langRoute}/home/robot-list`]);
  }
}
