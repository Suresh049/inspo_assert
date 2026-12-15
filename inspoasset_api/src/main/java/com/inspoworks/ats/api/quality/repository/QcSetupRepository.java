package com.inspoworks.ats.api.quality.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.QcSetup;

@Repository
public interface QcSetupRepository extends JpaRepository<QcSetup, Long> {

}
