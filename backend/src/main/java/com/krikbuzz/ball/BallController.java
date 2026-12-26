package com.krikbuzz.ball;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class BallController {

    private final BallService ballService;

    public BallController(BallService ballService) {
        this.ballService = ballService;
    }

    /**
     * FR-008 replay endpoint: returns every stored ball with seq greater than
     * since, in ascending seq order.
     */
    @GetMapping("/{id}/balls")
    public Map<String, List<BallDtos.BallEvent>> balls(
            @PathVariable String id,
            @RequestParam(name = "since", defaultValue = "0") long since) {
        return Map.of("balls", ballService.listBalls(id, since));
    }
}
