package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Site;

import java.util.Optional;


@Repository
public interface SiteRepository extends BaseRepository<Site, String>{

	Site findBySiteId(String siteId);

	List<Site> findBySiteName(String siteName);

@Query("SELECT s FROM Site s WHERE LOWER(s.siteName) = LOWER(:siteName)")
List<Site> findBySiteNameIgnoreCase(@Param("siteName") String siteName);
List<Site> findBySiteNameIgnoreCaseAndStatusIgnoreCase(String siteName, String status);

@Query(value = "SELECT COALESCE(MAX(CAST(REGEXP_REPLACE(site_id, '[^0-9]', '', 'g') AS INTEGER)), 0) FROM tbl_site WHERE site_id ~ '^SIT[0-9]+$'", nativeQuery = true)
int findMaxSiteSequence();

boolean existsBySiteId(String siteId);

@Query("SELECT s FROM Site s WHERE " +
       "s.status != 'DELETE' AND (" +
       "LOWER(s.siteId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(s.siteName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(s.siteType) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(s.status) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "ORDER BY COALESCE(s.modifiedOn,s.createdOn) DESC")
Page<Site> findBySearchData(@Param("search") String search, Pageable pageable);

@Query("SELECT s FROM Site s WHERE " +
       "s.status != 'DELETE' " +
       "ORDER BY COALESCE(s.modifiedOn,s.createdOn) DESC")
Page<Site> findAllPages(Pageable pageable);

@Query("SELECT s FROM Site s WHERE s.siteId = :siteId AND s.status = :status")
Optional<Site> findBySiteIdAndStatus(@Param("siteId") String siteId, @Param("status") String status);

List<Site> findAllByStatus(String status);

@Query(value ="select s from tbl_site AS s LEFT JOIN tbl_assets AS a on   s.site_id =a.site", nativeQuery = true)
List<Site> findBySiteIds(@Param("siteIds") List<String> siteIds);

List<Site> findByStatusIgnoreCase(String status);

}
