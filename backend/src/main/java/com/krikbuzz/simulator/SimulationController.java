package com.krikbuzz.simulator;

import com.krikbuzz.common.BadRequestException;
import com.krikbuzz.match.MatchService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class SimulationController {

    private final DemoSimulator simulator;
    private final MatchService matchService;

    public SimulationController(DemoSimulator simulator, MatchService matchService) {
        this.simulator = simulator;
        this.matchService = matchService;
    }

    /** Admin-only simulator control (FR-003 / AT-02). FAN calls receive 403. */
    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> simulate(@PathVariable String id,
                                        @RequestBody(required = false) Map<String, String> body) {
        matchService.getMatch(id);
        String action = body == null ? "start" : body.getOrDefault("action", "start");
        switch (action) {
            case "start" -> simulator.start();
            case "stop" -> simulator.stop();
            default -> throw new BadRequestException("action must be 'start' or 'stop'");
        }
        return simulator.status();
    }

    @GetMapping("/{id}/simulator/status")
    public Map<String, Object> status(@PathVariable String id) {
        matchService.getMatch(id);
        return simulator.status();
    }
}
