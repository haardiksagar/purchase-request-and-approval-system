package com.strainx.pr.dto;

import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.enums.ApprovalDecision;
import com.strainx.pr.model.enums.RequestStatus;
import com.strainx.pr.model.enums.Stage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PurchaseRequestResponse(
        Long id,
        String requesterName,
        String justification,
        RequestStatus status,
        BigDecimal totalAmount,
        String poNumber,
        Instant createdAt,
        List<ItemResponse> items,
        List<ApprovalResponse> approvals
) {
    public record ItemResponse(Long productId, String productName, Integer quantity,
                               BigDecimal unitPrice, BigDecimal lineTotal) {}

    public record ApprovalResponse(Stage stage, ApprovalDecision decision,
                                   String approverName, String comment, Instant decidedAt) {}

    public static PurchaseRequestResponse from(PurchaseRequest pr) {
        var items = pr.getItems().stream()
                .map(i -> new ItemResponse(
                        i.getProduct().getId(), i.getProductName(),
                        i.getQuantity(), i.getUnitPrice(), i.getLineTotal()))
                .toList();

        var approvals = pr.getApprovals().stream()
                .map(a -> new ApprovalResponse(
                        a.getStage(), a.getDecision(),
                        a.getApprover() != null ? a.getApprover().getFullName() : null,
                        a.getComment(), a.getDecidedAt()))
                .toList();

        return new PurchaseRequestResponse(
                pr.getId(), pr.getRequester().getFullName(), pr.getJustification(),
                pr.getStatus(), pr.getTotalAmount(), pr.getPoNumber(),
                pr.getCreatedAt(), items, approvals
        );
    }
}
