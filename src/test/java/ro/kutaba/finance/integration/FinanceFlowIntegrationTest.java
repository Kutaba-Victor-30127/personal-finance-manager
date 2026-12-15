package ro.kutaba.finance.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/**
 * End-to-end tests through HTTP, Spring Security, JPA and a real PostgreSQL.
 * Each test registers its own users with random names, so tests never depend on each other.
 */
class FinanceFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void userCanCreateTransactionsAndSeeThemInDashboard() throws Exception {
        String token = registerAndLogin();
        long categoryId = createCategory(token, "Food");

        createTransaction(token, "Salary", "3000.00", "INCOME", categoryId);
        createTransaction(token, "Lidl Floresti", "120.50", "EXPENSE", categoryId);

        mockMvc.perform(get("/api/dashboard").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(3000.00))
                .andExpect(jsonPath("$.totalExpenses").value(120.50))
                .andExpect(jsonPath("$.balance").value(2879.50))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    void userCannotSeeOrModifyAnotherUsersData() throws Exception {
        String ownerToken = registerAndLogin();
        long ownerCategoryId = createCategory(ownerToken, "Rent");
        long ownerTransactionId = createTransaction(ownerToken, "Rent December", "900.00", "EXPENSE", ownerCategoryId);

        String otherToken = registerAndLogin();

        // The other user's transaction list stays empty
        mockMvc.perform(get("/api/transactions").header(HttpHeaders.AUTHORIZATION, bearer(otherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Editing someone else's transaction looks exactly like editing a missing one
        long otherCategoryId = createCategory(otherToken, "Other");
        mockMvc.perform(put("/api/transactions/" + ownerTransactionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionJson("Hacked", "1.00", "EXPENSE", otherCategoryId)))
                .andExpect(status().isNotFound());

        // Using someone else's category id is rejected
        mockMvc.perform(post("/api/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionJson("Sneaky", "1.00", "EXPENSE", ownerCategoryId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void protectedEndpointsRequireAToken() throws Exception {
        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private String registerAndLogin() throws Exception {
        String username = "user_" + UUID.randomUUID().toString().substring(0, 8);
        String credentials = """
                {"username": "%s", "password": "secret123"}
                """.formatted(username);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isOk());

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(loginResponse, "$.accessToken");
    }

    private long createCategory(String token, String name) throws Exception {
        String response = mockMvc.perform(post("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"%s\"}".formatted(name)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private long createTransaction(String token, String title, String amount, String type, long categoryId)
            throws Exception {
        String response = mockMvc.perform(post("/api/transactions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transactionJson(title, amount, type, categoryId)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private static String transactionJson(String title, String amount, String type, long categoryId) {
        return """
                {"title": "%s", "amount": %s, "date": "2026-12-01", "type": "%s", "categoryId": %d}
                """.formatted(title, amount, type, categoryId);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
