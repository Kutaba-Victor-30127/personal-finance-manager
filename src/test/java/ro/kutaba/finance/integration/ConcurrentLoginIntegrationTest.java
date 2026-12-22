package ro.kutaba.finance.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/**
 * Reproduces a production bug: a user double-clicking "Login" sent several logins at once,
 * and all but one failed with 500 (StaleObjectStateException on the refresh token row).
 */
class ConcurrentLoginIntegrationTest extends AbstractIntegrationTest {

    private static final int PARALLEL_LOGINS = 8;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void simultaneousLoginsOfTheSameUserAllSucceed() throws Exception {
        String username = "user_" + UUID.randomUUID().toString().substring(0, 8);
        String credentials = """
                {"username": "%s", "password": "secret123"}
                """.formatted(username);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(status().isOk());

        // Every thread waits on the latch, then all of them send their login at the same moment
        CountDownLatch startTogether = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(PARALLEL_LOGINS);
        List<Future<MockHttpServletResponse>> results = new ArrayList<>();

        Callable<MockHttpServletResponse> login = () -> {
            startTogether.await();
            return mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(credentials))
                    .andReturn().getResponse();
        };

        for (int i = 0; i < PARALLEL_LOGINS; i++) {
            results.add(pool.submit(login));
        }
        startTogether.countDown();

        List<String> returnedRefreshTokens = new ArrayList<>();
        for (Future<MockHttpServletResponse> result : results) {
            MockHttpServletResponse response = result.get(30, TimeUnit.SECONDS);
            assertEquals(200, response.getStatus(), "every login must succeed, got: " + response.getContentAsString());
            returnedRefreshTokens.add(JsonPath.read(response.getContentAsString(), "$.refreshToken"));
        }
        pool.shutdown();

        // Still exactly one refresh token per user, and it is one of the tokens handed out
        List<String> storedTokens = jdbcTemplate.queryForList("""
                SELECT rt.token FROM refresh_tokens rt
                JOIN users u ON u.id = rt.user_id
                WHERE u.username = ?
                """, String.class, username);

        assertEquals(1, storedTokens.size());
        assertTrue(returnedRefreshTokens.contains(storedTokens.get(0)));

        // That stored token can actually be used
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\": \"%s\"}".formatted(storedTokens.get(0))))
                .andExpect(status().isOk());
    }
}
