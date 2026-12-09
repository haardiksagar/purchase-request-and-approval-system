package com.strainx.pr.dto;

import jakarta.validation.constraints.NotBlank;

public record ParseRequestInput(
        @NotBlank(message = "Prompt is required")
        String prompt
) {}
