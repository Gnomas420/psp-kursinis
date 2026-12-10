package lt.partijapro.tenant;

import jakarta.validation.Valid;
import lt.partijapro.batch.Condition;
import lt.partijapro.pricing.CostAllocationType;
import lt.partijapro.pricing.MarkdownType;
import lt.partijapro.pricing.PricingSettings;
import lt.partijapro.user.AppUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping("/me")
    public MeView me(@AuthenticationPrincipal AppUser user) {
        Tenant tenant = tenantService.require(user.getTenantId());
        return new MeView(user.getUsername(), user.getRole().name(), tenant.getId(), tenant.getName());
    }

    @GetMapping("/settings")
    public SettingsView settings(@AuthenticationPrincipal AppUser user) {
        return SettingsView.from(tenantService.require(user.getTenantId()));
    }

    @PutMapping("/settings")
    public SettingsView changeSettings(@AuthenticationPrincipal AppUser user,
                                       @Valid @RequestBody SettingsRequest request) {
        return SettingsView.from(tenantService.changeSettings(user.getTenantId(), request));
    }

    @GetMapping("/categories")
    public List<CategoryView> categories(@AuthenticationPrincipal AppUser user) {
        return tenantService.categories(user.getTenantId()).stream()
                .map(c -> new CategoryView(c.getName(), c.getCoefficient()))
                .toList();
    }

    @GetMapping("/conditions")
    public List<ConditionView> conditions() {
        return Arrays.stream(Condition.values())
                .map(c -> new ConditionView(c.name(), c.label(), c.coefficient()))
                .toList();
    }

    @GetMapping("/strategies")
    public StrategiesView strategies() {
        return new StrategiesView(Arrays.asList(CostAllocationType.values()), Arrays.asList(MarkdownType.values()));
    }

    public record MeView(String username, String role, String tenantId, String tenantName) {
    }

    public record SettingsView(BigDecimal targetMarkup, BigDecimal minMarkup, BigDecimal channelFee,
                               CostAllocationType costAllocation, MarkdownType markdown) {

        static SettingsView from(Tenant tenant) {
            PricingSettings settings = tenant.pricingSettings();
            return new SettingsView(settings.targetMarkup(), settings.minMarkup(), settings.channelFee(),
                    tenant.getCostAllocation(), tenant.getMarkdown());
        }
    }

    public record CategoryView(String name, BigDecimal coefficient) {
    }

    public record ConditionView(String code, String label, BigDecimal coefficient) {
    }

    public record StrategiesView(List<CostAllocationType> costAllocation, List<MarkdownType> markdown) {
    }
}
