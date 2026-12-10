package lt.partijapro.tenant;

import lt.partijapro.pricing.PricingSettings;
import lt.partijapro.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TenantService {

    private final TenantRepository tenantRepository;
    private final CategoryRepository categoryRepository;

    public TenantService(TenantRepository tenantRepository, CategoryRepository categoryRepository) {
        this.tenantRepository = tenantRepository;
        this.categoryRepository = categoryRepository;
    }

    public Tenant require(String tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new NotFoundException("Klientas " + tenantId + " nerastas"));
    }

    public List<Category> categories(String tenantId) {
        return categoryRepository.findAllByTenantIdOrderByName(tenantId);
    }

    @Transactional
    public Tenant changeSettings(String tenantId, SettingsRequest request) {
        Tenant tenant = require(tenantId);
        PricingSettings settings = new PricingSettings(request.targetMarkup(), request.minMarkup(), request.channelFee());
        tenant.changeSettings(settings, request.costAllocation(), request.markdown());
        return tenantRepository.save(tenant);
    }
}
