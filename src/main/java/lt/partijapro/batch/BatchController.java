package lt.partijapro.batch;

import jakarta.validation.Valid;
import lt.partijapro.user.AppUser;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/batches")
public class BatchController {

    private final BatchService batchService;
    private final Clock clock;

    public BatchController(BatchService batchService, Clock clock) {
        this.batchService = batchService;
        this.clock = clock;
    }

    @GetMapping
    public List<BatchSummary> list(@AuthenticationPrincipal AppUser user) {
        return batchService.list(user.getTenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BatchResponse create(@AuthenticationPrincipal AppUser user, @Valid @RequestBody CreateBatchRequest request) {
        return batchService.create(user.getTenantId(), request);
    }

    @GetMapping("/{id}")
    public BatchResponse get(@AuthenticationPrincipal AppUser user, @PathVariable Long id) {
        return batchService.get(user.getTenantId(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUser user, @PathVariable Long id) {
        batchService.delete(user.getTenantId(), id);
    }

    @GetMapping("/{id}/repricing")
    public List<RepricingItem> repricing(@AuthenticationPrincipal AppUser user, @PathVariable Long id,
                                         @RequestParam(required = false)
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);
        return batchService.repricing(user.getTenantId(), id, day);
    }
}
