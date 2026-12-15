# Asset Maintenance Requirements

## Objective

Implement a complete maintenance flow in the current asset management system so client teams can manage preventive and corrective maintenance (similar to SAP PM expectations), while reusing existing modules where possible.

## Current State (Already Available)

The system already has basic maintenance capability:

- `maintenance` module for service records (create, update, delete, list)
- `asset-detail` module maintenance modal (asset-level service history)
- `service-types`, `vendor`, `services` (vendor services), and `spare` masters
- `tickets` (incidents) and `inspections` modules that can support maintenance workflows

Current maintenance data is mostly "service record" style. Enterprise work order lifecycle and planning are not fully implemented.

## Functional Gaps To Address

### 1) Work Order Management

Add a dedicated work order entity and screens:

- Create work order from:
  - Maintenance plan (preventive)
  - Ticket/incident (corrective)
  - Manual request
- Required fields:
  - Work order number
  - Asset
  - Maintenance type (Preventive/Corrective/Breakdown)
  - Priority
  - Requested date, due date
  - Assignee (technician/team)
  - Vendor 
  - Estimated cost and actual cost
  - Description
- Work order status lifecycle:
  - Draft -> Open -> Assigned -> In Progress -> On Hold -> Completed -> Closed
  - Cancelled path

### 2) Preventive Maintenance Planning

Add maintenance plans:

- Plan template by asset type/model/category
- Frequency rules:
  - Daily/Weekly/Monthly/Quarterly/Yearly
  - Meter-based (hours, cycles, km) if applicable
- Auto-generate next due work orders
- Alert before due date (e.g., 7 days configurable)
- Escalation for overdue plans

### 3) Corrective Maintenance Flow

Integrate tickets with maintenance:

- Convert ticket to work order
- Capture root cause, action taken, downtime start/end
- Link work order back to ticket and asset
- Closure checklist and approval

### 4) Technician and Assignment Management

- Assign work orders to internal user or external vendor
- Track assignment history
- Start/stop timestamps
- Basic utilization view (open jobs per technician)

### 5) Spare Parts and Inventory Consumption

From each work order:

- Add consumed spare parts and quantity
- Validate available stock
- Post consumption and update balance
- Keep part-level cost for total maintenance costing

### 6) Attachments and Evidence

- Upload photos/documents for before/after work
- Upload invoice and service reports
- Keep files linked to work order and asset

### 7) SLA, Alerts, and Notifications

- SLA by priority/type:
  - Response target
  - Resolution target
- Notification triggers:
  - New work order
  - Assignment
  - Near due
  - Overdue
  - Completion pending approval

### 8) Approvals and Governance

- Optional approval for:
  - Work order closure
  - High-cost maintenance
  - External vendor jobs
- Record approver, timestamp, comments
- Audit trail for all status and field changes

### 9) Reporting and KPI Dashboard

Add maintenance KPIs:

- MTTR (mean time to repair)
- MTBF (mean time between failures)
- Breakdown count by asset/type/vendor
- PM compliance (% completed on time)
- Overdue work orders
- Cost by asset, vendor, department, period
- Downtime analysis

### 10) SAP Integration Readiness

If SAP remains source/target for some objects, define mapping:

- Asset <-> Equipment/Functional Location
- Work Order <-> SAP PM order
- Ticket/Notification <-> SAP notification
- Status mapping and sync rules
- Cost center / GL mapping
- Vendor and contract references
- Integration mode:
  - API near real-time (preferred)
  - Scheduled batch fallback
- Error reprocessing queue + reconciliation report

## Recommended Module-Level Changes

### Existing modules to extend

- `asset`
  - Add maintenance summary card in list/detail
  - Show next due date, open work orders, overdue flag
- `maintenance`
  - Upgrade from service-record CRUD to work order center
- `tickets`
  - Add "Create Work Order" action
- `inspection`
  - Add "Generate Corrective Work Order" from failed checks
- `reports`
  - Add maintenance KPI reports

### New modules/screens to add

- Maintenance Plan List/Create/Edit
- Work Order List/Detail/Execution
- Technician Workbench
- SLA/Escalation Rules
- Maintenance Dashboard

## Data Model Additions (High Level)

Add core tables/entities:

- `maintenance_plan`
- `maintenance_work_order`
- `maintenance_task`
- `maintenance_assignment_history`
- `maintenance_spare_consumption`
- `maintenance_attachment`
- `maintenance_checklist`
- `maintenance_approval`

## API Endpoints (Suggested)

- `GET/POST/PUT/DELETE maintenanceWorkOrder`
- `GET/POST/PUT/DELETE maintenancePlan`
- `POST maintenanceWorkOrder/{id}/assign`
- `POST maintenanceWorkOrder/{id}/start`
- `POST maintenanceWorkOrder/{id}/complete`
- `POST maintenanceWorkOrder/{id}/close`
- `POST maintenanceWorkOrder/{id}/consumeSpare`
- `POST maintenanceWorkOrder/{id}/attachment`
- `GET maintenanceDashboard`

## User Roles and Permissions

Define role access for:

- Requester
- Technician
- Maintenance Supervisor
- Maintenance Manager
- Store/Inventory user
- Approver
- Admin

Each role should have create/edit/approve/close visibility controls.

## Non-Functional Requirements

- Full audit logs for maintenance transactions
- Role-based security
- Search and filtering on all major maintenance screens
- Export to CSV/PDF for compliance reporting
- Mobile-friendly work order execution screens
- Good performance for list views (pagination/server-side filters)

## Delivery Approach (Phased)

### Phase 1 - Foundation (Quick Win)

- Work order entity and basic lifecycle
- Ticket to work order conversion
- Assignment + status updates
- Basic dashboard widgets

### Phase 2 - Preventive and Costing

- Maintenance plans and auto-scheduling
- Spare consumption integration
- SLA and overdue alerts
- Cost analytics

### Phase 3 - Governance and SAP Integration

- Approval workflow
- Advanced KPIs (MTTR/MTBF)
- SAP sync + reconciliation

## Acceptance Criteria (Minimum)

- User can create, assign, execute, and close work orders
- Preventive plan generates due work orders automatically
- Ticket can be converted to corrective work order
- Spare part consumption is recorded against work order
- KPI dashboard shows open/overdue/cost trends
- Audit logs capture all significant maintenance events

## Notes for Client Discussion

- Existing functionality is a good base, but currently focused on service records.
- For SAP-aligned maintenance operations, work order workflow and planning are the key missing parts.
- The above phased approach reduces risk and gives business value early.