package com.krikbuzz.prediction;

import com.krikbuzz.match.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/matches")
public class PredictionController {

    private final PredictionService predictionService;
    private final LeaderboardService leaderboardService;
    private final MatchService matchService;

    public PredictionController(PredictionService predictionService,
                                LeaderboardService leaderboardService,
                                MatchService matchService) {
        this.predictionService = predictionService;
        this.leaderboardService = leaderboardService;
        this.matchService = matchService;
    }

    @PostMapping("/{id}/predictions")
    public ResponseEntity<PredictionDtos.PredictionView> submit(
            Authentication authentication,
            @PathVariable String id,
            @Valid @RequestBody PredictionDtos.PredictionRequest request) {
        matchService.getMatch(id); // 404 when the match does not exist
        UUID userId = UUID.fromString(authentication.getName());
        Prediction prediction = predictionService.submit(userId, id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(PredictionDtos.PredictionView.from(prediction));
    }

    @GetMapping("/{id}/leaderboard")
    public Map<String, List<PredictionDtos.LeaderboardRow>> leaderboard(@PathVariable String id) {
        matchService.getMatch(id);
        return Map.of("leaderboard", leaderboardService.leaderboard(id));
    }

    @GetMapping("/{id}/predictions")
    public Map<String, Object> myPredictions(Authentication authentication, @PathVariable String id) {
        matchService.getMatch(id);
        UUID userId = UUID.fromString(authentication.getName());
        return Map.of(
                "predictions", predictionService.myPredictions(userId, id),
                "state", predictionService.state(userId, id, 1));
    }

    @GetMapping("/{id}/predictions/state")
    public PredictionDtos.PredictionState state(Authentication authentication, @PathVariable String id) {
        matchService.getMatch(id);
        UUID userId = UUID.fromString(authentication.getName());
        return predictionService.state(userId, id, 1);
    }
}
