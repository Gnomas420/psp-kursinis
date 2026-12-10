package lt.partijapro.pricing;

import java.util.function.Supplier;

public enum CostAllocationType {
    PAGAL_SVORI(WeightedCostAllocation::new);

    private final Supplier<CostAllocationStrategy> factory;

    CostAllocationType(Supplier<CostAllocationStrategy> factory) {
        this.factory = factory;
    }

    public CostAllocationStrategy create() {
        return factory.get();
    }
}
