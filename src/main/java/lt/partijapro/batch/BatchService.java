package lt.partijapro.batch;

import lt.partijapro.pricing.BatchInput;
import lt.partijapro.pricing.ItemInput;
import lt.partijapro.pricing.MarkdownSchedule;
import lt.partijapro.pricing.PricingEngine;
import lt.partijapro.pricing.PricingResult;
import lt.partijapro.tenant.Category;
import lt.partijapro.tenant.Tenant;
import lt.partijapro.tenant.TenantService;
import lt.partijapro.web.InvalidInputException;
import lt.partijapro.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BatchService {

    private final BatchRepository batchRepository;
    private final TenantService tenantService;

    public BatchService(BatchRepository batchRepository, TenantService tenantService) {
        this.batchRepository = batchRepository;
        this.tenantService = tenantService;
    }

    @Transactional
    public BatchResponse create(String tenantId, CreateBatchRequest request) {
        Tenant tenant = tenantService.require(tenantId);
        Map<String, BigDecimal> categoryCoefficients = categoryCoefficients(tenantId);

        BigDecimal otherCosts = request.otherCosts() == null ? BigDecimal.ZERO : request.otherCosts();
        Batch batch = new Batch(tenantId, request.name(), request.purchasePrice(), request.shippingCost(), otherCosts);
        List<ItemInput> itemInputs = new ArrayList<>();
        for (CreateBatchRequest.ItemRequest row : request.items()) {
            BigDecimal weight = weight(row, categoryCoefficients);
            for (int i = 0; i < row.quantityOrOne(); i++) {
                batch.addItem(new Item(tenantId, row.category(), row.condition(), row.manualCost(),
                        row.marketPrice(), row.listedOn()));
                itemInputs.add(new ItemInput(weight, row.manualCost(), row.marketPrice()));
            }
        }

        BatchInput batchInput = new BatchInput(batch.getPurchasePrice(), batch.getShippingCost(),
                batch.getOtherCosts(), itemInputs);
        PricingResult result = tenant.pricingEngine().calculate(batchInput, tenant.pricingSettings());

        batch.setTotalCost(result.totalCost());
        for (int i = 0; i < batch.getItems().size(); i++) {
            batch.getItems().get(i).applyPricing(result.items().get(i));
        }
        return BatchResponse.from(batchRepository.save(batch));
    }

    @Transactional(readOnly = true)
    public List<BatchSummary> list(String tenantId) {
        return batchRepository.findAllByTenantIdOrderByIdDesc(tenantId).stream()
                .map(BatchSummary::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchResponse get(String tenantId, Long batchId) {
        return BatchResponse.from(findOwnBatch(tenantId, batchId));
    }

    @Transactional
    public void delete(String tenantId, Long batchId) {
        batchRepository.delete(findOwnBatch(tenantId, batchId));
    }

    @Transactional(readOnly = true)
    public List<RepricingItem> repricing(String tenantId, Long batchId, LocalDate date) {
        Batch batch = findOwnBatch(tenantId, batchId);
        PricingEngine pricingEngine = tenantService.require(tenantId).pricingEngine();

        List<RepricingItem> result = new ArrayList<>();
        for (Item item : batch.getItems()) {
            if (item.getListedOn() == null) {
                continue;
            }
            MarkdownSchedule schedule = pricingEngine.markdown(
                    item.getRecommendedPrice(), item.getMinPrice(), item.getListedOn(), date);
            boolean priceDropped = schedule.currentPrice().compareTo(item.getRecommendedPrice()) < 0;
            if (priceDropped || schedule.needsReview()) {
                result.add(new RepricingItem(item.getId(), item.getCategory(), item.getListedOn(),
                        item.getRecommendedPrice(), schedule.currentPrice(), item.getMinPrice(),
                        schedule.needsReview(), schedule.steps()));
            }
        }
        return result;
    }

    private Batch findOwnBatch(String tenantId, Long batchId) {
        return batchRepository.findByIdAndTenantId(batchId, tenantId)
                .orElseThrow(() -> new NotFoundException("Partija " + batchId + " nerasta"));
    }

    private Map<String, BigDecimal> categoryCoefficients(String tenantId) {
        return tenantService.categories(tenantId).stream()
                .collect(Collectors.toMap(Category::getName, Category::getCoefficient));
    }

    private static BigDecimal weight(CreateBatchRequest.ItemRequest row, Map<String, BigDecimal> categoryCoefficients) {
        BigDecimal categoryCoefficient = categoryCoefficients.get(row.category());
        if (categoryCoefficient == null) {
            throw new InvalidInputException("Nežinoma kategorija: " + row.category());
        }
        return categoryCoefficient.multiply(row.condition().coefficient());
    }
}
