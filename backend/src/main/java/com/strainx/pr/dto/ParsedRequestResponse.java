package com.strainx.pr.dto;

import java.time.LocalDate;
import java.util.List;

public record ParsedRequestResponse(
        List<ParsedItem> items,
        LocalDate neededByDate,
        String justification
) {
    public record ParsedItem(Long productId, Integer quantity) {}
}
