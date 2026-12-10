package lt.partijapro.pricing;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static lt.partijapro.pricing.Money.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketPriceCostAllocationTest {

    private final MarketPriceCostAllocation allocation = new MarketPriceCostAllocation();

    @Test
    void splitsCostByMarketPrice() {
        List<ItemInput> items = List.of(
                new ItemInput(BigDecimal.ONE, null, of("30")),
                new ItemInput(BigDecimal.ONE, null, of("10")),
                new ItemInput(BigDecimal.ONE, null, of("10")));

        List<BigDecimal> costs = allocation.allocate(of("100"), items);

        assertThat(costs).containsExactly(of("60.00"), of("20.00"), of("20.00"));
    }

    @Test
    void manualCostStaysAndRestIsSplitByMarketPrice() {
        List<ItemInput> items = List.of(
                new ItemInput(BigDecimal.ONE, of("40"), null),
                new ItemInput(BigDecimal.ONE, null, of("20")),
                new ItemInput(BigDecimal.ONE, null, of("10")));

        List<BigDecimal> costs = allocation.allocate(of("100"), items);

        assertThat(costs).containsExactly(of("40.00"), of("40.00"), of("20.00"));
    }

    @Test
    void roundingKeepsEveryCent() {
        List<ItemInput> items = List.of(
                new ItemInput(BigDecimal.ONE, null, of("5")),
                new ItemInput(BigDecimal.ONE, null, of("5")),
                new ItemInput(BigDecimal.ONE, null, of("5")));

        List<BigDecimal> costs = allocation.allocate(of("100"), items);

        assertThat(costs).containsExactly(of("33.34"), of("33.33"), of("33.33"));
    }

    @Test
    void itemWithoutMarketPriceIsRejected() {
        List<ItemInput> items = List.of(
                new ItemInput(BigDecimal.ONE, null, of("30")),
                ItemInput.weighted("1"));

        assertThatThrownBy(() -> allocation.allocate(of("100"), items))
                .isInstanceOf(PricingException.class)
                .hasMessage("Skirstant pagal rinkos kainą, kiekviena prekė turi turėti rinkos kainą");
    }
}
