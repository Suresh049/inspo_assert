

export type AssetExecutiveSummary ={
  totalAsset: number,
  netValue: number,
  assetValue: number,
  currentFascalYearValue: number,
  deprecationValue: number,
  rentalAsset: number
}

export type AssetCategorySummary = {
  Buildings: number,
  BuildingImprovement: number,
  supplies: number,
  machinery: number,
  Vehicles: number,
  tools: number,
  ComputerEquipment: number,
  working: number,
  furnitureandFixtures: number,
  leaseholdimprovements: number,
  intangibleassets: number,
  avequipment: number
}

export type AssetStateSummary = {
  Workingstatus: number,
  expired: number,
  New: number,
  Repair: number
}

export type AdminDashboard = {
  assetExecutiveSummary : AssetExecutiveSummary,
  assetcategorySummary : AssetCategorySummary,
  assetStateSummary : AssetStateSummary
}


export class Review {
  reviewId!: number;
  review!: string;
  rating!: number;
  reviewedTo!: string;
  createdBy!: string;
}

export class VeteranStatistics {
  aGenderCount!: number;
  androgynousCount!: number;
  biGenderCount!: number;
  femaleCount!: number;
  maleCount!: number;
  transMenCount!: number;
  transWomenCount!: number;
  transgenderCount!: number;
}


export class RecentVeteran {
  veteranId!: number;
  veteranName!: string;
}

export class RecentDoctor {
  doctorId!: number;
  doctorName!: number;
  speciality!: string;
}
