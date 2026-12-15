package com.inspoworks.ats.api.masters.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetTransfer;
import com.inspoworks.ats.api.masters.repository.AssetTransferRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.model.Asset;
@Component
public class AssetTransferService implements BaseService<AssetTransfer, String> {
	private Logger logger = LogManager.getLogger(AssetTransferService.class);

	@Autowired
	private AssetTransferRepository repository;

	@Autowired
	private UserRepository userRepository;
	@Autowired
	private AssetRepository assetRepository;

	@Override
	public List<AssetTransfer> findAll() {
		try {
			User u = userRepository.findByEmail(SecurityUtil.getUserName());
			if (u != null) {
				List<AssetTransfer> asset = repository.findAll();
				if (!asset.isEmpty()) {
					return asset.stream()
							.sorted(Comparator.comparing(AssetTransfer::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public AssetTransfer findById(String id) {
		try {
			Optional<AssetTransfer> optional = repository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<AssetTransfer> create(AssetTransfer t) {
		Result<AssetTransfer> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {

            if (t.getSiteId() != null) {
                t.setBranchTo(t.getSiteId());
            }

            if (t.getAssetIds() != null && !t.getAssetIds().isEmpty()) {
                t.setAssetList(t.getAssetIds());
            }

				t.setTransferId(CommonUtil.getID("ATS", repository.count()));
				t.setStatus("Active");

				CommonUtil.setCreatedOn(t);
				repository.save(t);
				result.setCode("0000");
				result.setMessage("successfully created");
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetTransfer> update(AssetTransfer t) {
		Result<AssetTransfer> result = new Result<>();
		try {
			Optional<AssetTransfer> optional = repository.findById(t.getTransferId());
			if (optional.isPresent()) {
				AssetTransfer transfer = optional.get();
				transfer.setOrganization(t.getOrganization());
				transfer.setBranchFrom(t.getBranchFrom());
				transfer.setBranchTo(t.getBranchTo());
				transfer.setAssetList(t.getAssetList());
				transfer.setStatus(t.getStatus());
				repository.save(transfer);
				result.setCode("0000");
				result.setMessage("successfully updated");
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetTransfer> delete(String id) {
		Result<AssetTransfer> result = new Result<>();
		try {
		 AssetTransfer assetTransfer = repository.findById(id).orElse(null);
        if (assetTransfer == null) {
            result.setCode("1113");
            result.setMessage("Record not found");
            return result;
        }
        assetTransfer.setStatus("Inactive");
        CommonUtil.setModifiedOn(assetTransfer);
        repository.save(assetTransfer);
        result.setCode("0000");
        result.setMessage("Successfully inactive");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public Page<AssetTransfer> assetTransferPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return repository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return repository.findAllPages(pageable);
	    }
	}

}
