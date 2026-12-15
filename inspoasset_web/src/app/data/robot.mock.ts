import { RobotListItem } from '../models/robot.model';

export const ROBOT_MOCK_LIST: RobotListItem[] = [
  {
    assetId: 'ROB-001',
    assetName: 'Warehouse Mover Alpha',
    serialNumber: 'WM-2024-001',
    categoryName: 'Robot',
    status: 'Active',
    assetState: 'Active',
    currentLocation: 'Warehouse A – Zone 3',
    lastSeen: new Date(Date.now() - 2 * 60 * 1000).toISOString(),
    batteryLevel: 87,
    firmwareVersion: '2.1.4'
  },
  {
    assetId: 'ROB-002',
    assetName: 'Picker Bot Beta',
    serialNumber: 'PB-2024-002',
    categoryName: 'Robot',
    status: 'Idle',
    assetState: 'Idle',
    currentLocation: 'Warehouse B – Charging Station',
    lastSeen: new Date(Date.now() - 5 * 60 * 1000).toISOString(),
    batteryLevel: 100,
    firmwareVersion: '2.1.3'
  },
  {
    assetId: 'ROB-003',
    assetName: 'Inventory Scanner Gamma',
    serialNumber: 'IS-2024-003',
    categoryName: 'Robot',
    status: 'Maintenance',
    assetState: 'Maintenance',
    currentLocation: 'Service Bay 2',
    lastSeen: new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString(),
    batteryLevel: 45,
    firmwareVersion: '2.0.9'
  },
  {
    assetId: 'ROB-004',
    assetName: 'Delivery Runner Delta',
    serialNumber: 'DR-2024-004',
    categoryName: 'Robot',
    status: 'Active',
    assetState: 'Active',
    currentLocation: 'Loading Dock 1',
    lastSeen: new Date(Date.now() - 30 * 1000).toISOString(),
    batteryLevel: 62,
    firmwareVersion: '2.1.4'
  },
  {
    assetId: 'ROB-005',
    assetName: 'Sorter Bot Epsilon',
    serialNumber: 'SB-2024-005',
    categoryName: 'Robot',
    status: 'Offline',
    assetState: 'Offline',
    currentLocation: 'Warehouse A – Zone 1',
    lastSeen: new Date(Date.now() - 3 * 60 * 60 * 1000).toISOString(),
    batteryLevel: 12,
    firmwareVersion: '2.1.2'
  },
  {
    assetId: 'ROB-006',
    assetName: 'Pallet Handler Zeta',
    serialNumber: 'PH-2024-006',
    categoryName: 'Robot',
    status: 'Active',
    assetState: 'Active',
    currentLocation: 'Warehouse C – Zone 2',
    lastSeen: new Date(Date.now() - 1 * 60 * 1000).toISOString(),
    batteryLevel: 78,
    firmwareVersion: '2.1.4'
  },
  {
    assetId: 'ROB-007',
    assetName: 'Cleaner Bot Eta',
    serialNumber: 'CB-2024-007',
    categoryName: 'Robot',
    status: 'Idle',
    assetState: 'Idle',
    currentLocation: 'Main Corridor – Dock 2',
    lastSeen: new Date(Date.now() - 15 * 60 * 1000).toISOString(),
    batteryLevel: 94,
    firmwareVersion: '2.1.1'
  },
  {
    assetId: 'ROB-008',
    assetName: 'Inspection Rover Theta',
    serialNumber: 'IR-2024-008',
    categoryName: 'Robot',
    status: 'Active',
    assetState: 'Active',
    currentLocation: 'Warehouse B – Aisle 5',
    lastSeen: new Date(Date.now() - 45 * 1000).toISOString(),
    batteryLevel: 56,
    firmwareVersion: '2.1.4'
  }
];
