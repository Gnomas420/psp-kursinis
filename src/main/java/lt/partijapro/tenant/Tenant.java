package lt.partijapro.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lt.partijapro.pricing.CostAllocationType;
import lt.partijapro.pricing.MarkdownType;
import lt.partijapro.pricing.PricingEngine;
import lt.partijapro.pricing.PricingSettings;

import java.math.BigDecimal;

@Entity
@Table(name = "tenants")
public class Tenant {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal targetMarkup;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal minMarkup;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal channelFee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CostAllocationType costAllocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MarkdownType markdown;

    protected Tenant() {
    }

    public Tenant(String id, String name, PricingSettings settings) {
        this.id = id;
        this.name = name;
        changeSettings(settings, CostAllocationType.PAGAL_SVORI, MarkdownType.KAS_14_DIENU);
    }

    public void changeSettings(PricingSettings settings, CostAllocationType costAllocation, MarkdownType markdown) {
        this.targetMarkup = settings.targetMarkup();
        this.minMarkup = settings.minMarkup();
        this.channelFee = settings.channelFee();
        this.costAllocation = costAllocation;
        this.markdown = markdown;
    }

    public PricingSettings pricingSettings() {
        return new PricingSettings(targetMarkup, minMarkup, channelFee);
    }

    public PricingEngine pricingEngine() {
        return new PricingEngine(costAllocation.create(), markdown.create());
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public CostAllocationType getCostAllocation() {
        return costAllocation;
    }

    public MarkdownType getMarkdown() {
        return markdown;
    }
}
