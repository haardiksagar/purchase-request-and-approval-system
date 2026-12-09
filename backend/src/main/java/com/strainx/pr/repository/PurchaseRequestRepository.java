package com.strainx.pr.repository;

import com.strainx.pr.model.Entities.PurchaseRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {
    List<PurchaseRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);
    List<PurchaseRequest> findAllByOrderByCreatedAtDesc();
}
