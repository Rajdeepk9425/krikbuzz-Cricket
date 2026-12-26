package com.krikbuzz.admin;

import com.krikbuzz.ai.AiService;
import com.krikbuzz.ball.BallRepository;
import com.krikbuzz.chat.ChatMessageRepository;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.prediction.LeaderboardEntryRepository;
import com.krikbuzz.prediction.PredictionRepository;
import com.krikbuzz.realtime.MatchEventPublisher;
import com.krikbuzz.simulator.DemoSimulator;
import com.krikbuzz.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final LeaderboardEntryRepository leaderboardEntryRepository;
    private final MatchEventPublisher publisher;
    private final DemoSimulator simulator;
    private final AiService aiService;

    public AdminService(UserRepository userRepository,
                        MatchRepository matchRepository,
                        BallRepository ballRepository,
                        PredictionRepository predictionRepository,
                        ChatMessageRepository chatMessageRepository,
                        LeaderboardEntryRepository leaderboardEntryRepository,
                        MatchEventPublisher publisher,
                        DemoSimulator simulator,
                        AiService aiService) {
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.leaderboardEntryRepository = leaderboardEntryRepository;
        this.publisher = publisher;
        this.simulator = simulator;
        this.aiService = aiService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("registeredUsers", userRepository.count());
        totals.put("matches", matchRepository.count());
        totals.put("balls", ballRepository.count());
        totals.put("predictions", predictionRepository.count());
        totals.put("chatMessages", chatMessageRepository.count());
        totals.put("leaderboardEntries", leaderboardEntryRepository.count());
        stats.put("totals", totals);

        Map<String, Object> realtime = new LinkedHashMap<>();
        realtime.put("websocketConnections", publisher.totalConnections());
        stats.put("realtime", realtime);

        stats.put("simulator", simulator.status());

        Map<String, Object> health = new LinkedHashMap<>();
        health.put("database", "healthy");
        health.put("websocket", "healthy");
        health.put("aiProvider", aiService.provider().name());
        health.put("aiRemoteEnabled", aiService.isRemoteEnabled());
        stats.put("health", health);
        return stats;
    }
}
