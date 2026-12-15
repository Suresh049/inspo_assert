package com.inspoworks.ats.api.base.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.ListValue;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.repository.ListValueRepository;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetStateRepository;
import com.inspoworks.ats.api.masters.repository.BuildingRepository;
import com.inspoworks.ats.api.masters.repository.DepartmentRepository;
import com.inspoworks.ats.api.masters.repository.MakeRepository;
import com.inspoworks.ats.api.masters.repository.ModelRepository;
import com.inspoworks.ats.api.masters.repository.RoomRepository;
import com.inspoworks.ats.api.masters.repository.SiteRepository;
import com.inspoworks.ats.api.masters.repository.SourceFundRepository;
import com.inspoworks.ats.api.masters.repository.VendorRepository;
import com.inspoworks.ats.api.service.AssetService;

@Component
public class ListValueService implements BaseService<ListValue, String> {

	private Logger logger = LogManager.getLogger(ListValueService.class);

	@Autowired(required = true)
	ListValueRepository repository;

	

	@Autowired
	private VendorRepository vendorRepository;

	@Autowired
	private SourceFundRepository fundRepository;

	@Autowired
	private DepartmentRepository departmentRepository;

	@Autowired
	private MakeRepository manufacturerRepository;

	@Autowired
	private ModelRepository modelRepository;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private BuildingRepository buildingRepository;

	// TODO: Use userRepository if needed
	// @Autowired
	// private UserRepository userRepository;

	@Autowired
	private AssetClassificationRepository classificationRepository;

	@Autowired
	private SiteRepository branchRepository;

	@Autowired
	private AssetStateRepository assetStateRepository;
	
	
	
	@Autowired
	private AssetService assetRepository;
	
	
	
	

	@Override
	public List<ListValue> findAll() {
		try {
			return repository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@Override
	public ListValue findById(String id) {
		try {
			Optional<ListValue> v = repository.findById(id);
			if (v.isPresent()) {
				return v.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<ListValue> create(ListValue t) {
		Result<ListValue> result = new Result<>();
		try {

			ListValue h = findById(t.getKey());
			if (h == null) {
				CommonUtil.setCreatedOn(t);
				ListValue c = repository.save(t);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.LISTVALUECREATEDSUCCESSFULLY);
				result.setData(c);
				return result;
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.KEYALREADYEXIST);
				return result;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<ListValue> update(ListValue t) {
		Result<ListValue> result = new Result<>();
		try {
			CommonUtil.setModifiedOn(t);
			ListValue c = repository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			result.setData(c);
			return result;
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<ListValue> delete(String id) {
		Result<ListValue> result = new Result<>();
		try {

			Optional<ListValue> tr = repository.findById(id);

			if (tr.isPresent()) {
				repository.delete(tr.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(id + StringIteration.DELETEDSUCCESSFULLY);

				return result;
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Map<String, List<?>> masterDataList(String[] s) {
		Map<String, List<?>> map = new HashMap<>();
		try {

			for (String string : s) {
				if (string.equals("vendor")) {
					map.put("vendor", vendorRepository.findAll());
				}
				
				if (string.equals("asset")) {
					map.put("asset", assetRepository.findAll());
				}

				if (string.equals("department")) {
					map.put("department", departmentRepository.findAll());
				}

				if (string.equals("site")) {
					map.put("site", branchRepository.findAll());
				}

				if (string.equals("fundingSource")) {
					map.put("fundingSource", fundRepository.findAll());
				}

				if (string.equals("model")) {
					map.put("model", modelRepository.findAll());
				}

				if (string.equals("room")) {
					map.put("room", roomRepository.findAll());
				}

				if (string.equals("building")) {
					map.put("building", buildingRepository.findAll());
				}
				if (string.equals("manufacturer")) {
					map.put("manufacturer", manufacturerRepository.findAll());
				}

				if (string.equals("state")) {
					map.put("state", assetStateRepository.findAll());
				}
				if (string.equals("category")) {
					map.put("category", classificationRepository.findAll());
				}

			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return map;
	}

}
