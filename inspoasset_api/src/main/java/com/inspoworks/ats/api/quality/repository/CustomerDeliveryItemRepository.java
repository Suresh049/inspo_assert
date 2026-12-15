package com.inspoworks.ats.api.quality.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.CustomerDeliveryItem;

@Repository
public interface CustomerDeliveryItemRepository extends JpaRepository<CustomerDeliveryItem, Integer>{

	@Query("SELECT cdi FROM CustomerDeliveryItem AS cdi WHERE cdi.docEntry = :docEntry")
	List<CustomerDeliveryItem> findByEntry(@Param("docEntry") Integer dlnEntry);

}
