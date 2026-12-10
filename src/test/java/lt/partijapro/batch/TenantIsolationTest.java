package lt.partijapro.batch;

import lt.partijapro.web.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static lt.partijapro.demo.DemoDataLoader.LOBIS;
import static lt.partijapro.demo.DemoDataLoader.LOBIS_OWNER;
import static lt.partijapro.demo.DemoDataLoader.SPINTA;
import static lt.partijapro.demo.DemoDataLoader.SPINTA_OWNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TenantIsolationTest {

    private static final RequestPostProcessor LOBIS_USER = httpBasic(LOBIS_OWNER, "demo123");
    private static final RequestPostProcessor SPINTA_USER = httpBasic(SPINTA_OWNER, "demo123");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BatchService batchService;

    @Autowired
    private BatchRepository batchRepository;

    private Long lobisBatchId;

    @BeforeEach
    void findLobisBatch() {
        lobisBatchId = batchRepository.findAllByTenantIdOrderByIdDesc(LOBIS).stream()
                .filter(batch -> batch.getName().equals("Outlet dėžė #1"))
                .findFirst().orElseThrow().getId();
    }

    @Test
    void serviceDoesNotReturnOtherTenantsBatch() {
        assertThat(batchService.get(LOBIS, lobisBatchId).name()).isEqualTo("Outlet dėžė #1");

        assertThatThrownBy(() -> batchService.get(SPINTA, lobisBatchId))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void apiDoesNotReturnOtherTenantsBatch() throws Exception {
        mockMvc.perform(get("/api/batches/{id}", lobisBatchId).with(LOBIS_USER))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/batches/{id}", lobisBatchId).with(SPINTA_USER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Partija " + lobisBatchId + " nerasta"));

        mockMvc.perform(get("/api/batches/{id}/repricing", lobisBatchId).with(SPINTA_USER))
                .andExpect(status().isNotFound());
    }

    @Test
    void listContainsOnlyOwnBatches() throws Exception {
        mockMvc.perform(get("/api/batches").with(LOBIS_USER))
                .andExpect(jsonPath("$[*].name", hasItem("Outlet dėžė #1")));

        mockMvc.perform(get("/api/batches").with(SPINTA_USER))
                .andExpect(jsonPath("$[*].name", hasItem("Siunta iš Vokietijos")))
                .andExpect(jsonPath("$[*].name", not(hasItem("Outlet dėžė #1"))));
    }

    @Test
    void otherTenantCannotDeleteBatch() throws Exception {
        mockMvc.perform(delete("/api/batches/{id}", lobisBatchId).with(SPINTA_USER))
                .andExpect(status().isNotFound());

        assertThat(batchRepository.findByIdAndTenantId(lobisBatchId, LOBIS)).isPresent();
    }

    @Test
    void notLoggedInOrWrongPasswordIsRejected() throws Exception {
        mockMvc.perform(get("/api/batches"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/batches").with(httpBasic(LOBIS_OWNER, "blogas")))
                .andExpect(status().isUnauthorized());
    }
}
