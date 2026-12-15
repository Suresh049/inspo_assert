package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.dto.SpareData;
import com.inspoworks.ats.api.masters.model.Spare;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

@Repository
public interface SpareRepository extends BaseRepository<Spare, String> {

	@Query("SELECT p FROM Spare p WHERE " + "p.status != 'DELETE' AND ("
			+ "LOWER(p.assetId) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.spareId) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.partName) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.partNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.partPrice) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.partQuantity) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.site) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.vendor) LIKE LOWER(CONCAT('%', :search, '%')) OR "
			+ "LOWER(p.category) LIKE LOWER(CONCAT('%', :search, '%')))"
			+ "ORDER BY COALESCE(p.modifiedOn, p.createdOn) DESC")
	Page<Spare> findBySearchData(String search, Pageable pageable);

	@Query("SELECT p FROM Spare p WHERE p.status != 'DELETE' ORDER BY COALESCE(p.modifiedOn, p.createdOn) DESC")
	Page<Spare> findAllPages(Pageable pageable);

	@Query("SELECT s FROM Spare s WHERE s.spareId IN :ids")
	List<Spare> findAllBySpareIdIn(@Param("ids") List<String> ids);

	boolean existsByPartNameIgnoreCase(String partName);

	List<Spare> findByStatus(String status);

	boolean existsByPartNameIgnoreCaseAndSite(String partName, String site);

	@Query(value = "SELECT spare_id FROM tbl_spare ORDER BY CAST(SUBSTRING(spare_id FROM 4) AS INTEGER) DESC LIMIT 1", nativeQuery = true)
	String findMaxSpareId();

	boolean existsByPartNameAndPartNumberAndPartPriceAndSite(String partName, String partNumber, String partPrice,
			String site);

// @Query("SELECT new com.inspoworks.ats.api.dto.SpareData(s.spareId,s.partName,s.partNumber) FROM Spare s left join SpareAssetMapping as sam ON sam.spareId = s.spareId WHERE sam.assetId = :assetId")
// List<SpareData> getAssetWiseSpare(@Param("assetId") String assetId);

	@Query("""
			SELECT new com.inspoworks.ats.api.dto.SpareData(
			    s.spareId, s.partName, s.partNumber,
			    s.partPrice, s.partQuantity
			)
			FROM Spare s
			LEFT JOIN SpareAssetMapping sam ON sam.spareId = s.spareId
			WHERE sam.assetId = :assetId
			""")
	List<SpareData> getAssetWiseSpare(@Param("assetId") String assetId);

	Optional<Spare> findTopByOrderBySpareIdDesc();

	List<Spare> findByPartNameIgnoreCaseAndSiteAndStatusNot(String partName, String site, String status);

	List<Spare> findByPartNameIgnoreCaseAndStatusNot(String partName, String status);

	@Modifying
	@Query(value = "UPDATE tbl_spare SET part_quantity = GREATEST((CAST(part_quantity AS integer) - :qty), 0)::varchar WHERE spare_id = :partId", nativeQuery = true)
	int decrementQuantity(@Param("partId") String partId, @Param("qty") int qty);

	@Query(value = "SELECT CAST(part_quantity AS integer) FROM tbl_spare WHERE spare_id = :partId", nativeQuery = true)
	Integer getAvailableQuantity(@Param("partId") String partId);

	@Query("SELECT s FROM Spare s WHERE s.partNumber =:itemCode")
	Optional<Spare> findBySpareCode(@Param("itemCode") String itemCode);
}
