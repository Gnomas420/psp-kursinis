package lt.partijapro.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.Set;

public class SeasonalMarkdownPolicy implements MarkdownPolicy {

    private final Set<Month> saleMonths;
    private final BigDecimal reduction;

    public SeasonalMarkdownPolicy(Set<Month> saleMonths, BigDecimal reduction) {
        this.saleMonths = saleMonths;
        this.reduction = reduction;
    }

    public static SeasonalMarkdownPolicy springSale() {
        return new SeasonalMarkdownPolicy(Set.of(Month.MARCH, Month.APRIL, Month.MAY), new BigDecimal("0.20"));
    }

    @Override
    public MarkdownSchedule schedule(BigDecimal startPrice, BigDecimal minPrice, LocalDate listedOn, LocalDate date) {
        boolean isSaleSeason = saleMonths.contains(date.getMonth());
        if (!isSaleSeason || date.isBefore(listedOn)) {
            return new MarkdownSchedule(List.of(), startPrice, false);
        }
        BigDecimal reducedPrice = Money.floorToEuro(startPrice.multiply(BigDecimal.ONE.subtract(reduction)));
        BigDecimal salePrice = reducedPrice.max(minPrice);
        boolean needsReview = salePrice.compareTo(minPrice) <= 0;
        return new MarkdownSchedule(List.of(new MarkdownSchedule.Step(date, salePrice)), salePrice, needsReview);
    }
}
