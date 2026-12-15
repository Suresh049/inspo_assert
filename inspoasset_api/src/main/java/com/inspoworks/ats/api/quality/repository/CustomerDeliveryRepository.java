package com.inspoworks.ats.api.quality.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.CustomerDelivery;

@Repository
public interface CustomerDeliveryRepository extends JpaRepository<CustomerDelivery, Integer>{

	@Query("SELECT cd FROM CustomerDelivery AS cd WHERE cd.docEntry = :docEntry")
	Optional<CustomerDelivery> findByDocEntry(@Param("docEntry") Integer docEntry);

	@Query("SELECT cd FROM CustomerDelivery AS cd WHERE cd.docEntry = :docEntry AND cd.cardCode = :cardCode")
	List<CustomerDelivery> findByDocNumberAndCusCode(@Param("docEntry")String grNumber,@Param("cardCode") String cardCode);

	@Query("SELECT DISTINCT cd.cardCode FROM CustomerDelivery  AS cd ")
	List<String> getCustomerList();

}
