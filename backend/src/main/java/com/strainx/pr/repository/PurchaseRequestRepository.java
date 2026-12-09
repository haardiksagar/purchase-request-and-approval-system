package com.strainx.pr.repository;

import com.strainx.pr.model.Entities.PurchaseRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {}
