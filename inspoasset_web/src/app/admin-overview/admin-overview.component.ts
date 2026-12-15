import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { LangService } from '../lang.service';

export interface AdminOverviewItem {
  title: string;
  description: string;
  path: string;
  icon?: string;
}

export interface AdminOverviewSection {
  title: string;
  items: AdminOverviewItem[];
}

@Component({
  selector: 'app-admin-overview',
  templateUrl: './admin-overview.component.html',
  styleUrls: ['./admin-overview.component.scss'],
})
export class AdminOverviewComponent implements OnInit {
  langRoute: string = 'en';
  geographicalTabs: { title: string; tab: string }[] = [
    { title: 'Country', tab: 'country' },
    { title: 'State', tab: 'state' },
    { title: 'City', tab: 'city' },
  ];

  /** Sections and cards are aligned with catogoriesForAdminModule.md. */
  overviewSections: AdminOverviewSection[] = [
    {
      title: 'Location & Organizational Structure',
      items: [
        { title: 'Geographical', description: 'Manage country, state, city, and territory master data.', path: 'geographical', icon: 'fa-globe' },
        { title: 'Sites', description: 'Manage sites and branches.', path: 'sites', icon: 'fa-map-marker' },
        { title: 'Buildings', description: 'Manage buildings and premises.', path: 'building', icon: 'fa-building' },
        { title: 'Rooms', description: 'Manage rooms and locations within buildings.', path: 'room', icon: 'fa-door-open' },
        { title: 'Departments', description: 'Manage departments and cost centers.', path: 'department', icon: 'fa-sitemap' },
      ],
    },
    {
      title: 'Asset Classification & Master Data',
      items: [
        { title: 'Asset Type', description: 'Manage asset categories and types.', path: 'asset-type', icon: 'fa-tag' },
        { title: 'Asset Category', description: 'Manage asset and inventory categories.', path: 'category', icon: 'fa-folder' },
        { title: 'Attribute Definitions', description: 'Manage asset attribute definitions by category and data type.', path: 'attribute-definitions', icon: 'fa-list' },
        { title: 'Manufacturers', description: 'Manage manufacturer master data.', path: 'manufacturers', icon: 'fa-industry' },
        { title: 'Models', description: 'Manage asset models and variants.', path: 'models', icon: 'fa-cubes' },
      ],
    },
    {
      title: 'Asset Lifecycle & Operations',
      items: [
        { title: 'Asset State', description: 'Define asset lifecycle states.', path: 'asset-state', icon: 'fa-flag' },
        { title: 'Asset Transfer', description: 'Configure and track asset transfer workflows.', path: 'asset-transfer', icon: 'fa-exchange' },
        { title: 'Disposal Method', description: 'Manage disposal methods for assets.', path: 'disposal-method', icon: 'fa-trash' },
        { title: 'Inspection Questions', description: 'Manage inspection and audit questions.', path: 'question', icon: 'fa-question-circle' },
      ],
    },
    {
      title: 'Commercials & Vendor Management',
      items: [
        { title: 'Vendor', description: 'Manage vendors and suppliers.', path: 'vendor', icon: 'fa-truck' },
        { title: 'Contract Type', description: 'Define contract types for agreements.', path: 'contract-type', icon: 'fa-file-text' },
        { title: 'Service Types', description: 'Manage vendor service types.', path: 'service-types', icon: 'fa-wrench' },
        { title: 'Funding', description: 'Manage funding and source of funds.', path: 'funding', icon: 'fa-money' },
        { title: 'General Ledger', description: 'Manage general ledger and account codes.', path: 'general-ledger', icon: 'fa-book' },
      ],
    },
    {
      title: 'Governance, Security & Compliance',
      items: [
        { title: 'User Management', description: 'Manage user accounts, roles, and access.', path: 'user', icon: 'fa-users' },
        { title: 'Role Management', description: 'Define and manage roles and permissions.', path: 'role', icon: 'fa-user-circle' },
        { title: 'Conflict of Interest', description: 'Manage conflict of interest declarations and workflows.', path: 'conflict-of-interest', icon: 'fa-exclamation-triangle' },
        { title: 'Audit Logs', description: 'View system audit logs and track user actions and changes.', path: 'audit-logs', icon: 'fa-list-alt' },
        { title: 'Audit Reports', description: 'View and export audit-related reports and compliance.', path: 'audit-reports', icon: 'fa-clipboard' },
      ],
    },
  ];

  constructor(private lang: LangService, private router: Router) {}

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
  }

  getLink(item: AdminOverviewItem): string[] {
    return ['/', this.langRoute, 'home', item.path];
  }

  getGeographicalRoute(): string[] {
    return ['/', this.langRoute, 'home', 'geographical'];
  }

  openGeographicalDefault(): void {
    this.router.navigate(this.getGeographicalRoute(), {
      queryParams: { tab: 'country' },
    });
  }
}
