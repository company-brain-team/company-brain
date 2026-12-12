package fi.vamk.companybrain;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class ApiTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listsEveryLaptopAndTicket() throws Exception {
        mvc.perform(get("/api/laptops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.laptops", hasSize(6)))
                .andExpect(jsonPath("$.laptops[0].assetTag").value("LT-1042"));
        mvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tickets", hasSize(6)));
    }

    @Test
    void laptopLookupFindsTheCustomerAgreementAndTickets() throws Exception {
        mvc.perform(get("/api/laptops/LT-1042"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.laptop.assetTag").value("LT-1042"))
                .andExpect(jsonPath("$.laptop.model").value("Lenovo ThinkPad T14"))
                .andExpect(jsonPath("$.customer.name").value("Matti Virtanen"))
                .andExpect(jsonPath("$.customer.company").value("Nordic IT Oy"))
                .andExpect(jsonPath("$.agreements[0].fileUrl").value("/api/agreements/1/file"))
                .andExpect(jsonPath("$.tickets[*].ticketNumber", hasItem("TK-1001")))
                .andExpect(jsonPath("$.tickets[*].ticketNumber", hasItem("TK-1004")));
    }

    @Test
    void rejectsALaptopTagWithTheWrongShape() throws Exception {
        mvc.perform(get("/api/laptops/hello"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_input"))
                .andExpect(jsonPath("$.message").value("Asset tag must start with LT-"));
    }

    @Test
    void unknownLaptopIs404() throws Exception {
        mvc.perform(get("/api/laptops/LT-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"))
                .andExpect(jsonPath("$.message").value("No laptop with asset tag LT-9999"));
    }

    @Test
    void customerSearchMatchesTheCompanyName() throws Exception {
        mvc.perform(get("/api/customers").param("q", "west coast"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customers", hasSize(1)))
                .andExpect(jsonPath("$.customers[0].name").value("Mikko Laine"));
    }

    @Test
    void guideSearchServesOnlyTheCurrentVersion() throws Exception {
        mvc.perform(get("/api/guides/after-hours-support"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.markdown", containsString("Emergency support procedure")));

        mvc.perform(get("/api/guides").param("q", "Provide your laptop asset tag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guides", hasSize(0)));
    }

    @Test
    void agreementPdfIsDownloadable() throws Exception {
        mvc.perform(get("/api/agreements/1/file"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(content().string(containsString("%PDF")));
    }
}
