package lt.partijapro.pricing;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class MarketPriceCostAllocation implements CostAllocationStrategy {

    @Override
    public List<BigDecimal> allocate(BigDecimal totalCost, List<ItemInput> items) {
        List<ItemInput> itemsWeightedByMarketPrice = new ArrayList<>();
        for (ItemInput item : items) {
            if (!item.hasManualCost() && item.marketPrice() == null) {
                throw new PricingException("Skirstant pagal rinkos kainą, kiekviena prekė turi turėti rinkos kainą");
            }
            BigDecimal weight = item.hasManualCost() ? BigDecimal.ZERO : item.marketPrice();
            itemsWeightedByMarketPrice.add(new ItemInput(weight, item.manualCost(), item.marketPrice()));
        }
        return new WeightedCostAllocation().allocate(totalCost, itemsWeightedByMarketPrice);
    }
}
