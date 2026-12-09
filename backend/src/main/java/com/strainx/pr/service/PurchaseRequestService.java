package com.strainx.pr.service;

import com.strainx.pr.dto.CreateRequestDto;
import com.strainx.pr.dto.DecisionRequest;
import com.strainx.pr.dto.PurchaseRequestResponse;
import com.strainx.pr.exception.ApiException;
import com.strainx.pr.model.Entities.AppUser;
import com.strainx.pr.model.Entities.Approval;
import com.strainx.pr.model.Entities.Product;
import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.Entities.RequestItem;
import com.strainx.pr.model.enums.Action;
import com.strainx.pr.model.enums.ApprovalDecision;
import com.strainx.pr.model.enums.RequestStatus;
import com.strainx.pr.model.enums.Stage;
import com.strainx.pr.model.enums.UserRole;
import com.strainx.pr.repository.AppUserRepository;
import com.strainx.pr.repository.ApprovalRepository;
import com.strainx.pr.repository.ProductRepository;
import com.strainx.pr.repository.PurchaseRequestRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PurchaseRequestService {

    private final PurchaseRequestRepository requestRepo;
    private final ProductRepository productRepo;
    private final AppUserRepository userRepo;
    private final ApprovalRepository approvalRepo;

    @Transactional
    public PurchaseRequestResponse create(CreateRequestDto dto, String userEmail) {
        AppUser requester = getUser(userEmail);

        PurchaseRequest pr = new PurchaseRequest();
        pr.setRequester(requester);
        pr.setJustification(dto.justification().trim());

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

        if (dto.submit()) {
            pr.apply(Action.SUBMIT);
            addPendingApproval(pr, Stage.MANAGER);
        }

        return PurchaseRequestResponse.from(requestRepo.save(pr));
    }

    @Transactional(readOnly = true)
    public List<PurchaseRequestResponse> list(String userEmail) {
        AppUser user = getUser(userEmail);
        List<PurchaseRequest> list = (user.getRole() == UserRole.EMPLOYEE)
                ? requestRepo.findByRequesterIdOrderByCreatedAtDesc(user.getId())
                : requestRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(PurchaseRequestResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PurchaseRequestResponse getById(Long id, String userEmail) {
        AppUser user = getUser(userEmail);
        PurchaseRequest pr = getRequest(id);
        if (user.getRole() == UserRole.EMPLOYEE && !pr.getRequester().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only view your own requests");
        }
        return PurchaseRequestResponse.from(pr);
    }

    @Transactional
    public PurchaseRequestResponse submit(Long id, String userEmail) {
        AppUser user = getUser(userEmail);
        PurchaseRequest pr = getRequest(id);

        if (!pr.getRequester().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the requester can submit this request");
        }

        pr.apply(Action.SUBMIT);
        addPendingApproval(pr, Stage.MANAGER);
        return PurchaseRequestResponse.from(requestRepo.save(pr));
    }

    @Transactional
    public PurchaseRequestResponse decide(Long id, DecisionRequest dto, String userEmail) {
        if (dto.action() != Action.APPROVE && dto.action() != Action.REJECT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Action must be APPROVE or REJECT");
        }

        AppUser approver = getUser(userEmail);
        Stage stage = switch (approver.getRole()) {
            case MANAGER -> Stage.MANAGER;
            case PROCUREMENT -> Stage.PROCUREMENT;
            default -> throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only managers or procurement can decide");
        };

        ApprovalDecision decision = (dto.action() == Action.APPROVE)
                ? ApprovalDecision.APPROVED
                : ApprovalDecision.REJECTED;

        int updated = approvalRepo.recordDecision(id, stage, decision, approver, dto.comment(), Instant.now());
        if (updated == 0) {
            if (approvalRepo.existsByPurchaseRequestIdAndStage(id, stage)) {
                throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_DECISION",
                        "A decision has already been recorded for stage " + stage);
            }
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_TRANSITION",
                    "Request is not awaiting " + stage + " approval");
        }

        PurchaseRequest pr = getRequest(id);
        pr.apply(dto.action());

        if (pr.getStatus() == RequestStatus.PENDING_PROCUREMENT) {
            addPendingApproval(pr, Stage.PROCUREMENT);
        }

        return PurchaseRequestResponse.from(requestRepo.save(pr));
    }

    @Transactional
    public PurchaseRequestResponse order(Long id, String userEmail) {
        AppUser user = getUser(userEmail);
        if (user.getRole() != UserRole.PROCUREMENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only procurement can place orders");
        }

        PurchaseRequest pr = getRequest(id);
        pr.apply(Action.ORDER);
        pr.setPoNumber("PO-" + LocalDate.now().getYear() + "-" + String.format("%05d", pr.getId()));
        return PurchaseRequestResponse.from(requestRepo.save(pr));
    }

    private void addPendingApproval(PurchaseRequest pr, Stage stage) {
        Approval approval = new Approval();
        approval.setPurchaseRequest(pr);
        approval.setStage(stage);
        approval.setDecision(ApprovalDecision.PENDING);
        pr.getApprovals().add(approval);
    }

    private AppUser getUser(String email) {
        return userRepo.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }

    private PurchaseRequest getRequest(Long id) {
        return requestRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Purchase request not found: " + id));
    }
}
