package lt.partijapro.pricing;

public enum PriceFlag {
    LOSS_RISK("nuostolinga rizika"),
    NEEDS_REVIEW("reikia peržiūrėti");

    private final String label;

    PriceFlag(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
