package com.strainx.pr.dto;

import com.strainx.pr.model.enums.Action;
import jakarta.validation.constraints.NotNull;

public record DecisionRequest(
        @NotNull(message = "Action is required (APPROVE or REJECT)")
        Action action,
        String comment
) {}
