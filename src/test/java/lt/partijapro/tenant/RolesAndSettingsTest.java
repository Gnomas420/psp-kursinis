package lt.partijapro.tenant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static lt.partijapro.demo.DemoDataLoader.LOBIS_ASSISTANT;
import static lt.partijapro.demo.DemoDataLoader.LOBIS_OWNER;
import static lt.partijapro.demo.DemoDataLoader.SPINTA_OWNER;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class RolesAndSettingsTest {

    private static final RequestPostProcessor LOBIS_OWNER_USER = httpBasic(LOBIS_OWNER, "demo123");
    private static final RequestPostProcessor LOBIS_ASSISTANT_USER = httpBasic(LOBIS_ASSISTANT, "demo123");
    private static final RequestPostProcessor SPINTA_OWNER_USER = httpBasic(SPINTA_OWNER, "demo123");

    private static final String NEW_LOBIS_SETTINGS = """
            {"targetMarkup": 0.50, "minMarkup": 0.20, "channelFee": 0,
             "costAllocation": "PAGAL_SVORI", "markdown": "KAS_14_DIENU"}""";

    private static final String ONE_JEANS_FOR_20_EUR = """
            {"name": "Vieni džinsai", "purchasePrice": 20, "shippingCost": 0, "items": [
              {"category": "džinsai", "condition": "LABAI_GERA"}
            ]}""";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void assistantCanReadButCannotChangeSettings() throws Exception {
        mockMvc.perform(get("/api/settings").with(LOBIS_ASSISTANT_USER))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/settings").with(LOBIS_ASSISTANT_USER)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_LOBIS_SETTINGS))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Šiam veiksmui neturite teisių"));
    }

    @Test
    void assistantCanCreateBatch() throws Exception {
        createBatch(LOBIS_ASSISTANT_USER).andExpect(status().isCreated());
    }

    @Test
    void changingLobisSettingChangesOnlyLobisPrices() throws Exception {
        createBatch(LOBIS_OWNER_USER).andExpect(jsonPath("$.items[0].recommendedPrice").value(40.0));
        createBatch(SPINTA_OWNER_USER).andExpect(jsonPath("$.items[0].recommendedPrice").value(38.0));

        mockMvc.perform(put("/api/settings").with(LOBIS_OWNER_USER)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_LOBIS_SETTINGS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetMarkup").value(0.5));

        createBatch(LOBIS_OWNER_USER).andExpect(jsonPath("$.items[0].recommendedPrice").value(30.0));
        createBatch(SPINTA_OWNER_USER).andExpect(jsonPath("$.items[0].recommendedPrice").value(38.0));
    }

    private ResultActions createBatch(RequestPostProcessor user) throws Exception {
        return mockMvc.perform(post("/api/batches").with(user)
                .contentType(MediaType.APPLICATION_JSON).content(ONE_JEANS_FOR_20_EUR));
    }
}
