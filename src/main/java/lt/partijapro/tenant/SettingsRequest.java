package lt.partijapro.tenant;

import jakarta.validation.constraints.NotNull;
import lt.partijapro.pricing.CostAllocationType;
import lt.partijapro.pricing.MarkdownType;

import java.math.BigDecimal;

public record SettingsRequest(
        @NotNull BigDecimal targetMarkup,
        @NotNull BigDecimal minMarkup,
        @NotNull BigDecimal channelFee,
        @NotNull CostAllocationType costAllocation,
        @NotNull MarkdownType markdown) {
}
