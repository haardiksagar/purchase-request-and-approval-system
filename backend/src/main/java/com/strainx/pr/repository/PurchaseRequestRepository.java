package com.strainx.pr.repository;

import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, Long> {

    @Query("""
        SELECT pr FROM PurchaseRequest pr
        LEFT JOIN pr.requester.manager m
        WHERE pr.requester.id = :me
           OR (:role = 'MANAGER' AND m.id = :me)
           OR (:role = 'PROCUREMENT'
               AND (:all = true OR pr.status IN (
                   com.strainx.pr.model.enums.RequestStatus.PENDING_PROCUREMENT,
                   com.strainx.pr.model.enums.RequestStatus.APPROVED,
                   com.strainx.pr.model.enums.RequestStatus.ORDERED
               )))
        ORDER BY pr.createdAt DESC
    """)
    List<PurchaseRequest> findVisible(
            @Param("all") boolean all,
            @Param("me") Long me,
            @Param("role") String role
    );

    @Query("""
        SELECT DISTINCT pr FROM PurchaseRequest pr
        JOIN FETCH pr.requester
        LEFT JOIN FETCH pr.items
        WHERE pr.status = :status
        ORDER BY pr.orderedAt DESC, pr.createdAt DESC
    """)
    List<PurchaseRequest> findByStatusForExport(@Param("status") RequestStatus status);
}
