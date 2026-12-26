package com.krikbuzz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.ball.BallService;
import com.krikbuzz.ball.ExtraType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end API acceptance test (AT-01..AT-13 mapping) against a real Spring
 * context backed by H2. Validates auth, roles, the match contract, prediction
 * locking/scoring, leaderboard, chat limits, moderation and grounded AI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KrikbuzzApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BallService ballService;

    private String fanToken;
    private String fanName;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        fanName = "Fan " + UUID.randomUUID().toString().substring(0, 8);
        String email = (fanName + "@test.com").toLowerCase();

        MvcResult signup = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"StrongPass123!"}
                                """.formatted(fanName, email)))
                .andExpect(status().isCreated())
                .andReturn();
        fanToken = read(signup).path("token").asText();

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@krikbuzz.test","password":"Admin@Test123"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = read(adminLogin).path("token").asText();
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String createMatch() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/matches")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Test Match","battingTeam":"Alpha","bowlingTeam":"Beta",
                                 "venue":"Test Arena","format":"T20","targetRuns":150}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return read(result).path("id").asText();
    }

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void matchesIncludeAlwaysLiveDemo() throws Exception {
        mockMvc.perform(get("/api/matches").header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 'demo')]").exists());
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fanCannotControlSimulatorButAdminCan() throws Exception {
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"start\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"start\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true));

        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"stop\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(false));
    }

    @Test
    void fanCannotCreateMatches() throws Exception {
        mockMvc.perform(post("/api/matches")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Nope","battingTeam":"A","bowlingTeam":"B","format":"T20"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void predictionLifecycleLocksScorsAndRanks() throws Exception {
        String matchId = createMatch();

        // Submit for the next over (over 1) before it begins.
        mockMvc.perform(post("/api/matches/{id}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bucket").value("0-5"));

        // One prediction per fan per over.
        mockMvc.perform(post("/api/matches/{id}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}"))
                .andExpect(status().isConflict());

        // Only the next over can be predicted.
        mockMvc.perform(post("/api/matches/{id}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":5,\"bucket\":\"6-10\"}"))
                .andExpect(status().isBadRequest());

        // Bowl over 1: six legal dot balls -> 0 runs -> bucket 0-5 is correct.
        for (int i = 0; i < 6; i++) {
            ballService.addBall(matchId, 1, "A Batsman", "B Bowler", 0, ExtraType.NONE, false);
        }

        mockMvc.perform(get("/api/matches/{id}/leaderboard", matchId)
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaderboard[0].totalPoints").value(10))
                .andExpect(jsonPath("$.leaderboard[0].userName").value(fanName));
    }

    @Test
    void predictionIsLockedOnceOverStarts() throws Exception {
        String matchId = createMatch();

        // Bowl the first ball of over 1 -> over begins -> submissions for it lock.
        ballService.addBall(matchId, 1, "A Batsman", "B Bowler", 0, ExtraType.NONE, false);

        mockMvc.perform(post("/api/matches/{id}/predictions", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void chatRateLimitsFifthPlusOneAndModeratesAbuse() throws Exception {
        String matchId = createMatch();

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/matches/{id}/chat", matchId)
                            .header("Authorization", "Bearer " + fanToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\":\"Message number " + i + "\"}"))
                    .andExpect(status().isCreated());
        }

        // 6th message inside the rolling 10s window is rejected (429).
        mockMvc.perform(post("/api/matches/{id}/chat", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"One more\"}"))
                .andExpect(status().isTooManyRequests());

        // Abusive content is blocked with 422.
        mockMvc.perform(post("/api/matches/{id}/chat", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"you are an idiot\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void askTheMatchIsGroundedAndRefusesUnknownFacts() throws Exception {
        String matchId = createMatch();

        MvcResult grounded = mockMvc.perform(post("/api/matches/{id}/ask", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the current run rate?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grounded").value(true))
                .andReturn();
        assertThat(read(grounded).path("answer").asText()).contains("run rate");

        MvcResult refusal = mockMvc.perform(post("/api/matches/{id}/ask", matchId)
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the population of Mumbai?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grounded").value(false))
                .andReturn();
        assertThat(read(refusal).path("answer").asText())
                .contains("cannot answer that from the match data");
    }

    @Test
    void replayReturnsBallsAfterSinceInOrder() throws Exception {
        String matchId = createMatch();
        for (int i = 0; i < 3; i++) {
            ballService.addBall(matchId, 1, "A Batsman", "B Bowler", 1, ExtraType.NONE, false);
        }

        MvcResult result = mockMvc.perform(get("/api/matches/{id}/balls", matchId)
                        .param("since", "1")
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode balls = read(result).path("balls");
        assertThat(balls.size()).isEqualTo(2);
        assertThat(balls.get(0).path("seq").asLong()).isEqualTo(2);
        assertThat(balls.get(1).path("seq").asLong()).isEqualTo(3);
    }

    @Test
    void invalidJwtIsRejected() throws Exception {
        mockMvc.perform(get("/api/matches").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }
}
