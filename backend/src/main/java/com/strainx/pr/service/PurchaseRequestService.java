package com.strainx.pr.service;

import com.strainx.pr.dto.CreateRequestDto;
import com.strainx.pr.dto.PurchaseRequestResponse;
import com.strainx.pr.model.Entities.AppUser;
import com.strainx.pr.model.Entities.Product;
import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.Entities.RequestItem;
import com.strainx.pr.model.enums.RequestStatus;
import com.strainx.pr.repository.AppUserRepository;
import com.strainx.pr.repository.ProductRepository;
import com.strainx.pr.repository.PurchaseRequestRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class PurchaseRequestService {

    private final PurchaseRequestRepository requestRepo;
    private final ProductRepository productRepo;
    private final AppUserRepository userRepo;

    @Transactional
    public PurchaseRequestResponse create(CreateRequestDto dto, String userEmail) {
        AppUser requester = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        PurchaseRequest pr = new PurchaseRequest();
        pr.setRequester(requester);
        pr.setJustification(dto.justification().trim());
        pr.setStatus(dto.submit() ? RequestStatus.PENDING : RequestStatus.DRAFT);

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CreateRequestDto.ItemInput input : dto.items()) {
            Product product = productRepo.findById(input.productId())
                    .orElseThrow(() -> new EntityNotFoundException("Product not found: " + input.productId()));

            BigDecimal unitPrice = product.getUnitPriceInr().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice
                    .multiply(BigDecimal.valueOf(input.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            RequestItem item = new RequestItem();
            item.setPurchaseRequest(pr);
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setUnitPrice(unitPrice);
            item.setQuantity(input.quantity());
            item.setLineTotal(lineTotal);

            pr.getItems().add(item);
            totalAmount = totalAmount.add(lineTotal);
        }

        pr.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        return PurchaseRequestResponse.from(requestRepo.save(pr));
    }
}
