package lt.partijapro.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface MarkdownPolicy {

    MarkdownSchedule schedule(BigDecimal startPrice, BigDecimal minPrice, LocalDate listedOn, LocalDate date);
}
