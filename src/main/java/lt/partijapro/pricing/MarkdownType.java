package lt.partijapro.pricing;

import java.util.function.Supplier;

public enum MarkdownType {
    KAS_14_DIENU(FixedIntervalMarkdownPolicy::defaults),
    SEZONINIS(SeasonalMarkdownPolicy::springSale);

    private final Supplier<MarkdownPolicy> factory;

    MarkdownType(Supplier<MarkdownPolicy> factory) {
        this.factory = factory;
    }

    public MarkdownPolicy create() {
        return factory.get();
    }
}
