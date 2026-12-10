package lt.partijapro.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PricingEngine {

    private final CostAllocationStrategy costAllocation;
    private final MarkdownPolicy markdownPolicy;
    private final PriceCalculator priceCalculator = new PriceCalculator();

    public PricingEngine(CostAllocationStrategy costAllocation, MarkdownPolicy markdownPolicy) {
        this.costAllocation = costAllocation;
        this.markdownPolicy = markdownPolicy;
    }

    public PricingResult calculate(BatchInput batch, PricingSettings settings) {
        BigDecimal totalCost = batch.totalCost();
        List<BigDecimal> costs = costAllocation.allocate(totalCost, batch.items());

        List<ItemPricing> items = new ArrayList<>();
        for (int i = 0; i < costs.size(); i++) {
            items.add(priceCalculator.price(costs.get(i), batch.items().get(i).marketPrice(), settings));
        }
        return new PricingResult(totalCost, items);
    }

    public MarkdownSchedule markdown(BigDecimal price, BigDecimal minPrice, LocalDate listedOn, LocalDate date) {
        return markdownPolicy.schedule(price, minPrice, listedOn, date);
    }
}
