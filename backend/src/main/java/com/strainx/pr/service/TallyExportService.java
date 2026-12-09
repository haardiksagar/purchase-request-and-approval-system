package com.strainx.pr.service;

import com.strainx.pr.model.Entities.AppUser;
import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.enums.RequestStatus;
import com.strainx.pr.repository.AppUserRepository;
import com.strainx.pr.repository.PurchaseRequestRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TallyExportService {

    private static final DateTimeFormatter IST_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("Asia/Kolkata"));

    private final PurchaseRequestRepository requestRepo;
    private final AppUserRepository userRepo;
    private final AuthorizationService authService;

    @Transactional(readOnly = true)
    public StreamingResponseBody exportCsv(RequestStatus status, String userEmail) {
        AppUser actor = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        authService.assertIsProcurement(actor);

        List<PurchaseRequest> rows = requestRepo.findByStatusForExport(status);

        return outputStream -> {
            try (var writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {
                writer.write("RequestNo,PONumber,OrderedDate,Requester,TotalINR,LineItemsSummary\n");

                for (PurchaseRequest pr : rows) {
                    String requestNo = String.format("PR-%05d", pr.getId());
                    String poNumber = pr.getPoNumber() != null ? pr.getPoNumber() : "";
                    String orderedDate = pr.getOrderedAt() != null ? IST_DATE.format(pr.getOrderedAt()) : "";
                    String requester = pr.getRequester().getFullName();
                    String totalInr = pr.getTotalAmount().toPlainString();
                    String summary = pr.getItems().stream()
                            .map(i -> i.getProductName() + " x" + i.getQuantity())
                            .collect(Collectors.joining("; "));

                    writer.write(String.join(",",
                            csv(requestNo),
                            csv(poNumber),
                            csv(orderedDate),
                            csv(requester),
                            csv(totalInr),
                            csv(summary)
                    ));
                    writer.newLine();
                }
                writer.flush();
            }
        };
    }

    private String csv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
