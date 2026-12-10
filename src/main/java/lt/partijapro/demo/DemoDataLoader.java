package lt.partijapro.demo;

import lt.partijapro.batch.BatchService;
import lt.partijapro.batch.Condition;
import lt.partijapro.batch.CreateBatchRequest;
import lt.partijapro.batch.CreateBatchRequest.ItemRequest;
import lt.partijapro.pricing.PricingSettings;
import lt.partijapro.tenant.Category;
import lt.partijapro.tenant.CategoryRepository;
import lt.partijapro.tenant.Tenant;
import lt.partijapro.tenant.TenantRepository;
import lt.partijapro.user.AppUser;
import lt.partijapro.user.AppUserRepository;
import lt.partijapro.user.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
@ConditionalOnProperty(name = "partijapro.demo-data", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    public static final String LOBIS = "lobis";
    public static final String SPINTA = "spinta";

    public static final String LOBIS_OWNER = "ona";
    public static final String LOBIS_ASSISTANT = "petras";
    public static final String SPINTA_OWNER = "jonas";

    private final TenantRepository tenantRepository;
    private final CategoryRepository categoryRepository;
    private final AppUserRepository userRepository;
    private final BatchService batchService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String demoPassword;

    public DemoDataLoader(TenantRepository tenantRepository, CategoryRepository categoryRepository,
                          AppUserRepository userRepository, BatchService batchService,
                          PasswordEncoder passwordEncoder, Clock clock,
                          @Value("${partijapro.demo-password}") String demoPassword) {
        this.tenantRepository = tenantRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.batchService = batchService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        LocalDate today = LocalDate.now(clock);

        tenantRepository.save(new Tenant(LOBIS, "Vintažo lobis", PricingSettings.defaults()));
        addCategories(LOBIS, "striukė", "3", "džinsai", "2", "marškinėliai", "1", "suknelė", "2");
        addUser(LOBIS_OWNER, LOBIS, Role.SAVININKAS);
        addUser(LOBIS_ASSISTANT, LOBIS, Role.PADEJEJAS);

        batchService.create(LOBIS, new CreateBatchRequest("Outlet dėžė #1",
                money("180"), money("20"), BigDecimal.ZERO, List.of(
                new ItemRequest("striukė", Condition.LABAI_GERA, 1, money("50"), null, today.minusDays(3)),
                new ItemRequest("džinsai", Condition.LABAI_GERA, 3, null, null, today.minusDays(28)),
                new ItemRequest("marškinėliai", Condition.LABAI_GERA, 8, null, null, today.minusDays(3)),
                new ItemRequest("marškinėliai", Condition.LABAI_GERA, 1, null, money("9"), today.minusDays(3)))));

        batchService.create(LOBIS, new CreateBatchRequest("Urmo maišas (apvalinimas)",
                money("100"), BigDecimal.ZERO, BigDecimal.ZERO, List.of(
                new ItemRequest("marškinėliai", Condition.LABAI_GERA, 3, null, null, null))));

        tenantRepository.save(new Tenant(SPINTA, "Antra spinta", new PricingSettings(
                new BigDecimal("0.80"), new BigDecimal("0.15"), new BigDecimal("0.05"))));
        addCategories(SPINTA, "striukė", "4", "džinsai", "2", "marškinėliai", "1", "batai", "3");
        addUser(SPINTA_OWNER, SPINTA, Role.SAVININKAS);

        batchService.create(SPINTA, new CreateBatchRequest("Siunta iš Vokietijos",
                money("95"), money("12.50"), money("5"), List.of(
                new ItemRequest("batai", Condition.GERA, 2, null, null, today.minusDays(10)),
                new ItemRequest("džinsai", Condition.NAUJA, 2, null, null, today.minusDays(10)),
                new ItemRequest("marškinėliai", Condition.GERA, 5, null, null, today.minusDays(45)))));
    }

    private void addUser(String username, String tenantId, Role role) {
        userRepository.save(new AppUser(username, passwordEncoder.encode(demoPassword), tenantId, role));
    }

    private void addCategories(String tenantId, String... namesAndCoefficients) {
        for (int i = 0; i < namesAndCoefficients.length; i += 2) {
            BigDecimal coefficient = new BigDecimal(namesAndCoefficients[i + 1]);
            categoryRepository.save(new Category(tenantId, namesAndCoefficients[i], coefficient));
        }
    }

    private static BigDecimal money(String amount) {
        return new BigDecimal(amount).setScale(2);
    }
}
