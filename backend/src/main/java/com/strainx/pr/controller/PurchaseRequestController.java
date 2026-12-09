package com.strainx.pr.controller;

import com.strainx.pr.dto.CreateRequestDto;
import com.strainx.pr.dto.DecisionRequest;
import com.strainx.pr.dto.PurchaseRequestResponse;
import com.strainx.pr.service.PurchaseRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    @GetMapping
    public List<PurchaseRequestResponse> list(@RequestParam(defaultValue = "false") boolean all,
                                              Authentication auth) {
        return requestService.list(all, auth.getName());
    }

    @GetMapping("/{id}")
    public PurchaseRequestResponse getById(@PathVariable Long id, Authentication auth) {
        return requestService.getById(id, auth.getName());
    }

    @PostMapping("/{id}/submit")
    public PurchaseRequestResponse submit(@PathVariable Long id, Authentication auth) {
        return requestService.submit(id, auth.getName());
    }

    @PostMapping("/{id}/decision")
    public PurchaseRequestResponse decide(@PathVariable Long id,
                                          @Valid @RequestBody DecisionRequest dto,
                                          Authentication auth) {
        return requestService.decide(id, dto, auth.getName());
    }

    @PostMapping("/{id}/order")
    public PurchaseRequestResponse order(@PathVariable Long id, Authentication auth) {
        return requestService.order(id, auth.getName());
    }
}
