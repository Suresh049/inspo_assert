package com.inspoworks.ats.api.quality.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>{

	
	@Query("SELECT COUNT(*) FROM Customer AS cp ")
	Integer findAllActiveCount();
	

	@Query(value = """
    SELECT * FROM tbl_customers c
    WHERE (CAST(:search AS text) IS NULL
        OR LOWER(c.card_code) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.card_name)  LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))
    ORDER BY COALESCE(c.modified_on, c.created_on) DESC
    """,
    countQuery = """
    SELECT COUNT(*) FROM tbl_customers c
    WHERE (CAST(:search AS text) IS NULL
        OR LOWER(c.card_code) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.card_name)  LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))
    """,
    nativeQuery = true)
Page<Customer> findByFilters(
    @Param("search")    String search,
    Pageable pageable);

	@Query("SELECT cp FROM Customer AS cp WHERE cp.cardCode =:cardCode")
	Optional<Customer> findByCardCode(@Param("cardCode")String cardCode);


	@Query("SELECT cp FROM Customer AS cp WHERE cp.cardCode IN ( :cusCodeList)")
	List<Customer> findBycustomers(@Param("cusCodeList") List<String> cusCodeList);

}
