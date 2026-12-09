package com.strainx.pr.dto;

import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.enums.RequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PurchaseRequestResponse(
        Long id,
        String requesterName,
        String justification,
        RequestStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        List<ItemResponse> items
) {
    public record ItemResponse(
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {}

    public static PurchaseRequestResponse from(PurchaseRequest pr) {
        var itemDtos = pr.getItems().stream()
                .map(i -> new ItemResponse(
                        i.getProduct().getId(),
                        i.getProductName(),
                        i.getQuantity(),
                        i.getUnitPrice(),
                        i.getLineTotal()))
                .toList();

        return new PurchaseRequestResponse(
                pr.getId(),
                pr.getRequester().getFullName(),
                pr.getJustification(),
                pr.getStatus(),
                pr.getTotalAmount(),
                pr.getCreatedAt(),
                itemDtos
        );
    }
}
