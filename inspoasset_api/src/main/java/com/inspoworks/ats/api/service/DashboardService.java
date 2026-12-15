
package com.inspoworks.ats.api.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.dto.AssetDTO;
import com.inspoworks.ats.api.dto.DashboardFilterData;
import com.inspoworks.ats.api.masters.model.AssetClassification;
import com.inspoworks.ats.api.masters.model.AssetState;
import com.inspoworks.ats.api.masters.model.AssetType;
import com.inspoworks.ats.api.masters.model.BrokenAsset;
import com.inspoworks.ats.api.masters.model.Building;
import com.inspoworks.ats.api.masters.model.Department;
import com.inspoworks.ats.api.masters.model.DisposeAsset;
import com.inspoworks.ats.api.masters.model.DonateAsset;
import com.inspoworks.ats.api.masters.model.LostAsset;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.model.RepairAsset;
import com.inspoworks.ats.api.masters.model.Room;
import com.inspoworks.ats.api.masters.model.SellAsset;
import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.masters.model.Vendor;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetStateRepository;
import com.inspoworks.ats.api.masters.repository.DepartmentRepository;
import com.inspoworks.ats.api.masters.repository.MakeRepository;
import com.inspoworks.ats.api.masters.repository.VendorRepository;
import com.inspoworks.ats.api.masters.service.AssetClassificationService;
import com.inspoworks.ats.api.masters.service.AssetStateService;
import com.inspoworks.ats.api.masters.service.AssetTypeService;
import com.inspoworks.ats.api.masters.service.BrokenAssetService;
import com.inspoworks.ats.api.masters.service.BuildingService;
import com.inspoworks.ats.api.masters.service.DisposeAssetService;
import com.inspoworks.ats.api.masters.service.DonateAssetService;
import com.inspoworks.ats.api.masters.service.LostAssetService;
import com.inspoworks.ats.api.masters.service.RepairAssetService;
import com.inspoworks.ats.api.masters.service.RoomService;
import com.inspoworks.ats.api.masters.service.SellAssetService;
import com.inspoworks.ats.api.masters.service.SiteService;
import com.inspoworks.ats.api.model.AdminDashboard;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.FilterCard;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

/**
 *
 * DashboardController - It is used for controlling the APIs for Dashboard like
 * - Admin, Doctor, Channel Partner
 *
 *
 * @author Kaliyugan
 *
 */
@Component
public class DashboardService {

	/**
	 *
	 *
	 *
	 *
	 *
	 * @return
	 */

	@Autowired
	private AssetRepository assetRepo;

	@Autowired
	private UserRepository userRepo;

	@Autowired
	private VendorRepository vendorRepo;

	@Autowired
	private DepartmentRepository departmentRepo;

	@Autowired
	private AssetClassificationRepository assetClassificationRepo;

	@Autowired
	private AssetStateRepository assetStateRepo;

	@Autowired
	private MakeRepository assetManufacturerRepo;

	@Autowired
	private SiteService siteService;

	@Autowired
	private BuildingService buildingService;

	@Autowired
	private RoomService roomService;

	@Autowired
	private AssetStateService assetStateService;

	@Autowired
	private AssetTypeService assetTypeService;

	@Autowired
    private AssetClassificationRepository classificationRepository;

	// TODO: Use departmentService if needed
	// @Autowired
	// private DepartmentService departmentService;

	@Autowired
	private AssetService assetService;

	@Autowired
	private AssetClassificationService assetClassificationService;

	@Autowired
	private FilterCardService filterCardService;

	@Autowired
	private DonateAssetService donateAssetService;

	@Autowired
	private RepairAssetService repairAssetService;

	@Autowired
	private DisposeAssetService disposeAssetService;

	@Autowired
	private SellAssetService sellAssetService;

	@Autowired
	private LostAssetService lostAssetService;

	@Autowired
	private BrokenAssetService brokenAssetService;

	public Map<String, Object> getAdminSummary() {
		Map<String, Object> map = new HashMap<String, Object>();
		try {
			User user = userRepo.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<Asset> assets = assetRepo.findAll();
//			   mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is( user.getOrgId())), Asset.class);
				// int assetsize=(int) assetRepo.count();
				if (!assets.isEmpty()) {
					map = updateChartsList(assets);
				}
			}

		} catch (Exception e) {
			return map;
		}
		return map;
	}

	public Map<String, Object> updateChartsList(List<Asset> assets) {
		Map<String, Object> map = new HashMap<>();
		AdminDashboard adminExecutive = new AdminDashboard();
		List<String> category = new ArrayList<>();
		List<String> assetstate = new ArrayList<>();
		List<String> vendorList = new ArrayList<>();
		List<String> departmentList = new ArrayList<>();
		List<String> manufacturerList = new ArrayList<>();
		List<FilterCard> filterCards = filterCardService.findAll().stream()
				.sorted(Comparator.comparingInt(FilterCard::getOrder)).collect(Collectors.toList());

		int totalAssetCount = 0;
		int activeAssetCount = 0;
		int donatedAssetCount = 0;
		int repairAssetCount = 0;
		int diposeAssetCount = 0;
		int soldAssetCount = 0;
		int lostAssetCount = 0;
		int brokenAssetCount = 0;
		try {

			if (!assets.isEmpty()) {
				for (Asset asset : assets) {
					totalAssetCount += asset.getCost();
					DonateAsset donateAsset = donateAssetService.findByAssetId(asset.getAssetId());
					if (null != donateAsset) {
						donatedAssetCount++;
					}
					RepairAsset repairAsset = repairAssetService.findByAssetId(asset.getAssetId());
					if (null != repairAsset) {
						repairAssetCount++;
					}
					DisposeAsset disposeAsset = disposeAssetService.findByAssetId(asset.getAssetId());
					if (null != disposeAsset) {
						diposeAssetCount++;
					}

					SellAsset sellAsset = sellAssetService.findByAssetId(asset.getAssetId());
					if (null != sellAsset) {
						soldAssetCount++;
					}

					LostAsset lostAsset = lostAssetService.findByAssetId(asset.getAssetId());
					if (null != lostAsset) {
						lostAssetCount++;
					}

					BrokenAsset brokenAsset = brokenAssetService.findByAssetId(asset.getAssetId());
					if (null != brokenAsset) {
						brokenAssetCount++;
					}
					if (asset.getCategory() != null) {
						Optional<AssetClassification> acs = assetClassificationRepo.findById(asset.getCategory());
						AssetClassification ac = acs.orElse(null);
						if (ac != null) {
							category.add(ac.getDescription().replaceAll("\\s", ""));
						}
					}
					if (asset.getAssetState() != null) {
						AssetState currentState = assetStateRepo.findByAssetStateId(asset.getAssetState());
						if (currentState != null) {
							assetstate.add(currentState.getAssetState().replaceAll("\\s", ""));
							if (currentState.getAssetState().equalsIgnoreCase("active")) {
								activeAssetCount++;
							}
						}
					}
					if (asset.getVendor() != null) {
						Optional<Vendor> vendors = vendorRepo.findById(asset.getVendor());
						Vendor vendor = vendors.orElse(null);
						if (vendor != null) {
							vendorList.add(vendor.getName().replaceAll("\\s", ""));
						}
					}
					if (asset.getDepartment() != null) {
						Optional<Department> departments = departmentRepo.findById(asset.getDepartment());
						Department department = departments.orElse(null);
						if (department != null) {
							departmentList.add(department.getDepartmentName().replaceAll("\\s", ""));
						}

					}
					if (asset.getManufacturer() != null) {
						Optional<Make> manufacturers = assetManufacturerRepo.findById(asset.getManufacturer());
						Make manufacturer = manufacturers.orElse(null);
						if (manufacturer != null) {
							manufacturerList.add(manufacturer.getMakeName().replaceAll("\\s", ""));
						}
					}

				}
				adminExecutive.setTotalAsset(assets.size());
				adminExecutive.setAssetValue(totalAssetCount);
				adminExecutive.setActiveAssetCount(activeAssetCount);
				adminExecutive.setDonated(donatedAssetCount);
				adminExecutive.setUnderRepaired(repairAssetCount);
				adminExecutive.setDisposed(diposeAssetCount);
				adminExecutive.setSold(soldAssetCount);
				adminExecutive.setLost(lostAssetCount);
				adminExecutive.setBroken(brokenAssetCount);

				if (!filterCards.isEmpty() && !assets.isEmpty()) {

					for (FilterCard card : filterCards) {
						updateCardData(card, adminExecutive);
					}

				}
			}

			map.put("assetcategorySummary", getCountOftheGivenList(category));
			map.put("assetStateSummary", getCountOftheGivenList(assetstate));
			map.put("vendorSummary", getCountOftheGivenList(vendorList));
			map.put("assetExecutiveSummary", adminExecutive);
			map.put("assetDepartmentSummary", getCountOftheGivenList(departmentList));
			map.put("assetManufacturerSummary", getCountOftheGivenList(manufacturerList));
			map.put("filterCard", filterCards);
			System.err.println(map);
			return map;
		} catch (Exception e) {
			System.out.println(e.toString());
		}

		return map;
	}

	private void updateCardData(FilterCard card, AdminDashboard data) {

		switch (card.getName()) {
		case "AVAILABLE_ASSET":
			card.setValue(String.valueOf(data.getTotalAsset()));
			break;
		case "ASSET_VALUE":
			card.setValue(String.valueOf(data.getAssetValue()));
			break;
		case "ACTIVE_ASSET":
			card.setValue(String.valueOf(data.getTotalAsset()));
			break;
		case "DONATED":
			card.setValue(String.valueOf(data.getDonated()));
			break;
		case "UNDER_REPAIR":
			card.setValue(String.valueOf(data.getUnderRepaired()));
		case "DISPOSED":
			card.setValue(String.valueOf(data.getDisposed()));
			break;
		case "SOLD":
			card.setValue(String.valueOf(data.getSold()));
			break;
		case "LOST":
			card.setValue(String.valueOf(data.getLost()));
			break;
		case "BROKEN":
			card.setValue(String.valueOf(data.getBroken()));
			break;
		default:
			break;
		}

	}

	public Map<String, Integer> getCountOftheGivenList(List<String> list) {
		Map<String, Integer> map = new HashMap<>();
		Set<String> unique = new HashSet<String>(list);
		for (String key : unique) {
			map.put(key, Collections.frequency(list, key));
		}
		System.err.println("Count result ->>>  " + map);
		return map;
	}

	public Map<String, Object> getAllAssetDetails() {

		Map<String, Object> map = new HashMap<>();

		List<Site> sites = siteService.findAll();
		List<Building> buildings = buildingService.findAll();
		List<Room> rooms = roomService.findAll();
		List<AssetState> states = assetStateService.findAll();
		List<AssetType> assetTypes = assetTypeService.findAll();
		List<AssetClassification> category = assetClassificationService.findAll();

		map.put("sites", (sites != null && sites.size() > 0) ? sites : new ArrayList<Site>());
		map.put("buildings", (buildings != null && buildings.size() > 0) ? buildings : new ArrayList<Building>());
		map.put("rooms", (rooms != null && rooms.size() > 0) ? rooms : new ArrayList<Room>());
		map.put("assetStates", (states != null && states.size() > 0) ? states : new ArrayList<AssetState>());
		map.put("assetTypes", (assetTypes != null && assetTypes.size() > 0) ? assetTypes : new ArrayList<AssetType>());
		map.put("category",
				(category != null && category.size() > 0) ? category : new ArrayList<AssetClassification>());

		return map;
	}

	public Map<String, Object> getByType(String type, List<String> IDs) {

		Map<String, Object> map = new HashMap<>();
		List<Building> buildings = new ArrayList<>();
		List<Room> rooms = new ArrayList<>();
		if (type.equalsIgnoreCase("siteId")) {
			buildings = buildingService.findBySiteIds(IDs);
			map.put("buildings", buildings.size() > 0 ? buildings : new ArrayList<Building>());
			System.err.println(buildings);
		} else if (type.equalsIgnoreCase("locationId")) {
			rooms = roomService.findByBuildingIds(IDs);
			map.put("rooms", rooms.size() > 0 ? rooms : new ArrayList<Room>());
			System.err.println(rooms);
		} else if (type.equalsIgnoreCase("assetType")) {
        List<AssetClassification> categories = classificationRepository.findByAssetTypeIdInAndStatusIgnoreCase(IDs, "active");
        map.put("categories", categories.size() > 0 ? categories : new ArrayList<AssetClassification>());
        System.err.println(categories);
    }

		return map;
	}

	public Map<String, Object> getAdminDashboardSummaryByFilters(DashboardFilterData filterData) {
		Map<String, Object> map = new HashMap<>();
		List<Asset> assets = new ArrayList<Asset>();
		User user = userRepo.findByEmail(SecurityUtil.getUserName());

		// List<Building> buildings =
		// buildingService.findBySiteIdAndBuildingId(filterData.getLocationId(),filterData.getSiteId());
//		List<Room> rooms = roomService.findRoomIdAndByBuildingId(filterData.getRoomId(), filterData.getLocationId());
//		List<AssetClassification> categorys = assetClassificationService.findByDepartMentIdAndSiteId(filterData.getCategoryId());
//		List<AssetType> assetTypes=new ArrayList<AssetType>();
//		if(null!=filterData.getAssetType()) {
//		assetTypes.add(assetTypeService.findById(filterData.getAssetType()));
//		}
//		List<AssetState> states = assetStateService.findByAssetState(filterData.getAssetState());

//		if(null!=filterData.getSiteId()) {
//		sites.add(siteService.findById(filterData.getSiteId()));
//		}else {
//			sites=siteService.findAll();
//		}
		if (user != null) {
			assets = assetService.findByFilters(filterData);
			if (!assets.isEmpty()) {

				if (filterData.isOnlyAssets()) {

					for (Asset asset : assets) {
						AssetDTO assetdto = assetRepo.joinValueByAssets(asset.getAssetId());
						assetService.joinValues(asset, assetdto);
					}
					map.put("assets", assets);
					return map;
				}

				map = updateChartsList(assets);
			}
		}

//		map.put("sites", null!=sites && sites.size()> 0 ? sites : new ArrayList<Site>());
//		map.put("buildings",null!=buildings && buildings.size() > 0 ? buildings : new ArrayList<Building>());
//		map.put("rooms",null!=rooms && rooms.size() > 0 ? rooms : new ArrayList<Room>());
//		map.put("assetStates", null!=states && states.size() > 0 ? states : new ArrayList<AssetState>());
//		map.put("categorys", null!=categorys &&categorys.size()>0 ? categorys : new ArrayList<AssetClassification>());
//		map.put("assetTypes", null!=assetTypes && assetTypes.size() > 0 ? assetTypes : new ArrayList<AssetType>());
//		map.put("assets", null!=assets &&assets.size()> 0 ? assets :new ArrayList<Asset>());
		return map;
	}

}

class AssetWithDetails {
	private String assetId;
	private String description;

	public AssetWithDetails() {
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	@Override
	public String toString() {
		return "AssetWithDetails{" +
				"assetId='" + assetId + '\'' +
				", description='" + description + '\'' +
				'}';
	}
}
