export type DASHBOARD_FITLER_CARD = {
  id : string ,
  label : string,
  value : string,
  footer ?: string | number,
  icon : string,
  name : string,
  show : boolean
}

export type FILTER = {
  siteId ?: string,
  locationId ?: string,
  roomId?: string,
  categoryId ?: string,
  assetType?: string,
  assetState ?: string,
}
