package com.strainx.pr.job;

import com.strainx.pr.model.Entities.Approval;
import com.strainx.pr.model.Entities.PurchaseRequest;
import com.strainx.pr.model.enums.Stage;
import com.strainx.pr.repository.ApprovalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class StaleApprovalJob {

    private static final int DEFAULT_STALE_HOURS = 48;
    private final ApprovalRepository approvalRepo;

    @Scheduled(cron = "0 0 * * * *")
    @Transactional(readOnly = true)
    public void scheduledRun() {
        runCheck(DEFAULT_STALE_HOURS);
    }

    @Transactional(readOnly = true)
    public int runCheck(int staleHours) {
        Instant now = Instant.now();
        Instant cutoff = now.minus(Duration.ofHours(staleHours));
        List<Approval> stale = approvalRepo.findStalePending(cutoff);

        if (stale.isEmpty()) {
            log.info("[StaleApprovalJob] No pending approvals older than {}h.", staleHours);
            return 0;
        }

        for (Approval approval : stale) {
            PurchaseRequest pr = approval.getPurchaseRequest();
            long ageHours = Duration.between(approval.getCreatedAt(), now).toHours();
            String assignee = resolveAssignee(approval);

            String whatsappPayload = """

                    ==================== [WHATSAPP ALERT] ====================
                    To: %s
                    Message:
                    ⚠️ *Pending Approval Reminder*
                    • Request: PR-%05d
                    • Requester: %s
                    • Amount: ₹%s INR
                    • Stage: %s (waiting %dh)
                    Please review and approve/reject in StrainX PR Portal.
                    ==========================================================
                    """.formatted(
                    assignee,
                    pr.getId(),
                    pr.getRequester().getFullName(),
                    pr.getTotalAmount().toPlainString(),
                    approval.getStage(),
                    ageHours
            );

            log.warn(whatsappPayload);
        }

        log.info("[StaleApprovalJob] Logged {} stale approval alert(s).", stale.size());
        return stale.size();
    }

    private String resolveAssignee(Approval approval) {
        if (approval.getStage() == Stage.MANAGER && approval.getPurchaseRequest().getRequester().getManager() != null) {
            var mgr = approval.getPurchaseRequest().getRequester().getManager();
            return mgr.getFullName() + " <" + mgr.getEmail() + ">";
        }
        return "Procurement Team <procurement@strainx.test>";
    }
}
