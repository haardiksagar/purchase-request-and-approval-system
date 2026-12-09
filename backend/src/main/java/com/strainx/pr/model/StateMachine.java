package com.strainx.pr.model;

import com.strainx.pr.exception.ApiException;
import com.strainx.pr.model.enums.Action;
import com.strainx.pr.model.enums.RequestStatus;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static com.strainx.pr.model.enums.Action.*;
import static com.strainx.pr.model.enums.RequestStatus.*;

public final class StateMachine {

    private record Transition(RequestStatus from, Action action) {}

    private static final Map<Transition, RequestStatus> TRANSITIONS = Map.of(
            new Transition(DRAFT, SUBMIT),                PENDING_MANAGER,
            new Transition(PENDING_MANAGER, APPROVE),     PENDING_PROCUREMENT,
            new Transition(PENDING_MANAGER, REJECT),      REJECTED,
            new Transition(PENDING_PROCUREMENT, APPROVE), APPROVED,
            new Transition(PENDING_PROCUREMENT, REJECT),  REJECTED,
            new Transition(APPROVED, ORDER),              ORDERED
    );

    private StateMachine() {}

    public static RequestStatus next(RequestStatus current, Action action) {
        RequestStatus target = TRANSITIONS.get(new Transition(current, action));
        if (target == null) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_TRANSITION",
                    "Cannot apply " + action + " when status is " + current
            );
        }
        return target;
    }
}
