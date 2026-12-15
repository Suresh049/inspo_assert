export interface RobotListItem {
  assetId: string;
  assetName: string;
  serialNumber: string;
  categoryName: string;
  status?: string;
  assetState?: string;
  currentLocation: string;
  lastSeen: string;
  batteryLevel?: number;
  firmwareVersion?: string;
  latitude?: number;
  longitude?: number;
}
