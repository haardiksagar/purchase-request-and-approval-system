package com.strainx.pr.controller;

import com.strainx.pr.dto.CreateRequestDto;
import com.strainx.pr.dto.DecisionRequest;
import com.strainx.pr.dto.OrderRequest;
import com.strainx.pr.dto.PurchaseRequestResponse;
import com.strainx.pr.job.StaleApprovalJob;
import com.strainx.pr.model.enums.RequestStatus;
import com.strainx.pr.service.PurchaseRequestService;
import com.strainx.pr.service.TallyExportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class PurchaseRequestController {

    private final PurchaseRequestService requestService;
    private final TallyExportService tallyExportService;
    private final StaleApprovalJob staleApprovalJob;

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
    public PurchaseRequestResponse order(@PathVariable Long id,
                                         @RequestBody(required = false) OrderRequest dto,
                                         Authentication auth) {
        String poNumber = (dto != null) ? dto.poNumber() : null;
        return requestService.order(id, poNumber, auth.getName());
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<StreamingResponseBody> export(
            @RequestParam(defaultValue = "ORDERED") RequestStatus status,
            Authentication auth) {

        StreamingResponseBody stream = tallyExportService.exportCsv(status, auth.getName());
        String filename = "tally-export-" + status.name().toLowerCase() + ".csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(stream);
    }

    @PostMapping("/jobs/stale-approvals")
    public Map<String, Object> triggerStaleApprovalJob(
            @RequestParam(defaultValue = "48") int hours,
            Authentication auth) {
        requestService.assertIsProcurement(auth.getName());
        int alertsSent = staleApprovalJob.runCheck(hours);
        return Map.of("thresholdHours", hours, "alertsLogged", alertsSent);
    }
}
