package com.strainx.pr.controller;

import com.strainx.pr.dto.CreateRequestDto;
import com.strainx.pr.dto.PurchaseRequestResponse;
import com.strainx.pr.service.PurchaseRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class PurchaseRequestController {

    private final PurchaseRequestService requestService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseRequestResponse create(@Valid @RequestBody CreateRequestDto dto, Authentication auth) {
        return requestService.create(dto, auth.getName());
    }
}
