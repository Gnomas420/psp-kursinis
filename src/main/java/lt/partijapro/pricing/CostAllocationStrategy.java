package lt.partijapro.pricing;

import java.math.BigDecimal;
import java.util.List;

public interface CostAllocationStrategy {

    List<BigDecimal> allocate(BigDecimal totalCost, List<ItemInput> items);
}
