package com.strainx.pr.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateRequestDto(
        @NotBlank(message = "Justification is required")
        @Size(min = 20, message = "Justification must be at least 20 characters")
        String justification,

        @NotEmpty(message = "At least one item is required")
        List<@Valid ItemInput> items,

        boolean submit
) {
    public record ItemInput(
            @NotNull(message = "Product ID is required")
            Long productId,

            @NotNull(message = "Quantity is required")
            @Min(value = 1, message = "Quantity must be greater than 0")
            Integer quantity
    ) {}
}
