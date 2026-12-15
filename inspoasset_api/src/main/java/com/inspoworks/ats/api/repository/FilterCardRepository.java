package com.inspoworks.ats.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.model.FilterCard;

@Repository()
public interface FilterCardRepository extends BaseRepository<FilterCard, String> {
	
	@Query(value = "select * from tbl_filter_card",nativeQuery = true)
	List<FilterCard> findAll();

}
