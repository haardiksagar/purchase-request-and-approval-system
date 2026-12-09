package com.strainx.pr.service;

import com.strainx.pr.exception.ApiException;
import com.strainx.pr.model.Entities.AppUser;
import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.enums.Stage;
import com.strainx.pr.model.enums.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AuthorizationService {

    public void assertCanSubmit(PurchaseRequest pr, AppUser actor) {
        if (!pr.getRequester().getId().equals(actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_REQUESTER",
                    "Only the requester can submit this request");
        }
    }

    public Stage assertCanDecide(PurchaseRequest pr, AppUser actor) {
        if (pr.getRequester().getId().equals(actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SELF_APPROVAL_FORBIDDEN",
                    "You cannot approve or reject your own request");
        }

        if (actor.getRole() == UserRole.MANAGER) {
            AppUser managerOfRecord = pr.getRequester().getManager();
            if (managerOfRecord == null || !managerOfRecord.getId().equals(actor.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "NOT_STEP_APPROVER",
                        "Only the requester's manager can approve this step");
            }
            return Stage.MANAGER;
        }

        if (actor.getRole() == UserRole.PROCUREMENT) {
            return Stage.PROCUREMENT;
        }

        throw new ApiException(HttpStatus.FORBIDDEN, "NOT_STEP_APPROVER",
                "You are not authorized to decide on this request");
    }

    public void assertCanOrder(AppUser actor) {
        if (actor.getRole() != UserRole.PROCUREMENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_PROCUREMENT",
                    "Only procurement can place orders");
        }
    }

    public void assertIsProcurement(AppUser actor) {
        if (actor.getRole() != UserRole.PROCUREMENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_PROCUREMENT",
                    "Only procurement can perform this operation");
        }
    }

    public void assertCanView(PurchaseRequest pr, AppUser actor) {
        if (actor.getRole() == UserRole.PROCUREMENT) {
            return;
        }
        if (pr.getRequester().getId().equals(actor.getId())) {
            return;
        }
        if (actor.getRole() == UserRole.MANAGER) {
            AppUser manager = pr.getRequester().getManager();
            if (manager != null && manager.getId().equals(actor.getId())) {
                return;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "You do not have access to this purchase request");
    }
}
