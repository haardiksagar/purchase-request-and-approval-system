package com.strainx.pr.repository;

import com.strainx.pr.model.Entities.AppUser;
import com.strainx.pr.model.Entities.Approval;
import com.strainx.pr.model.enums.ApprovalDecision;
import com.strainx.pr.model.enums.Stage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Approval a
           SET a.decision = :decision,
               a.approver = :approver,
               a.comment = :comment,
               a.decidedAt = :decidedAt
         WHERE a.purchaseRequest.id = :requestId
           AND a.stage = :stage
           AND a.decision = com.strainx.pr.model.enums.ApprovalDecision.PENDING
    """)
    int recordDecision(
            @Param("requestId") Long requestId,
            @Param("stage") Stage stage,
            @Param("decision") ApprovalDecision decision,
            @Param("approver") AppUser approver,
            @Param("comment") String comment,
            @Param("decidedAt") Instant decidedAt
    );

    boolean existsByPurchaseRequestIdAndStage(Long purchaseRequestId, Stage stage);

    @Query("""
        SELECT a FROM Approval a
        JOIN FETCH a.purchaseRequest pr
        JOIN FETCH pr.requester r
        LEFT JOIN FETCH r.manager
        WHERE a.decision = com.strainx.pr.model.enums.ApprovalDecision.PENDING
          AND a.createdAt < :cutoff
        ORDER BY a.createdAt ASC
    """)
    List<Approval> findStalePending(@Param("cutoff") Instant cutoff);
}
