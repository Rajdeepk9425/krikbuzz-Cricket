package com.krikbuzz.match;

import com.krikbuzz.ball.BallDtos;
import com.krikbuzz.ball.BallService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final BallService ballService;

    public MatchController(MatchService matchService, BallService ballService) {
        this.matchService = matchService;
        this.ballService = ballService;
    }

    /** FR-005: list matches; always includes the always-live demo match (id 'demo'). */
    @GetMapping
    public List<MatchDtos.MatchSummary> matches() {
        return matchService.listMatches();
    }

    @GetMapping("/{id}")
    public Map<String, Object> match(@PathVariable String id) {
        matchService.getMatch(id);
        return Map.of(
                "match", matchService.summaryOrThrow(id),
                "scoreboard", matchService.scoreboard(id));
    }

    /** Admin-only match creation (admin dashboard match management). */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MatchDtos.MatchSummary> create(@Valid @RequestBody MatchDtos.MatchCreateRequest request) {
        Match match = matchService.createMatch(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.summary(match));
    }
}
