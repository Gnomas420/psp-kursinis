package lt.partijapro.pricing;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static lt.partijapro.pricing.Money.of;
import static org.assertj.core.api.Assertions.assertThat;

class SeasonalMarkdownPolicyTest {

    private final SeasonalMarkdownPolicy policy = SeasonalMarkdownPolicy.springSale();
    private final LocalDate listedOn = LocalDate.of(2026, 1, 10);

    @Test
    void priceDropsTwentyPercentInSpring() {
        MarkdownSchedule schedule = policy.schedule(of("40"), of("24"), listedOn, LocalDate.of(2026, 4, 15));

        assertThat(schedule.currentPrice()).isEqualTo(of("32"));
        assertThat(schedule.needsReview()).isFalse();
    }

    @Test
    void priceStaysTheSameOutsideSaleSeason() {
        MarkdownSchedule schedule = policy.schedule(of("40"), of("24"), listedOn, LocalDate.of(2026, 7, 1));

        assertThat(schedule.currentPrice()).isEqualTo(of("40"));
        assertThat(schedule.steps()).isEmpty();
    }

    @Test
    void priceDoesNotGoBelowMinimum() {
        MarkdownSchedule schedule = policy.schedule(of("25"), of("24"), listedOn, LocalDate.of(2026, 3, 1));

        assertThat(schedule.currentPrice()).isEqualTo(of("24"));
        assertThat(schedule.needsReview()).isTrue();
    }
}
