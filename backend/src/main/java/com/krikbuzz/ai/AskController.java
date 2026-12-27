package com.krikbuzz.ai;

import com.krikbuzz.match.MatchService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class AskController {

    private final MatchQaService matchQaService;
    private final MatchService matchService;

    public AskController(MatchQaService matchQaService, MatchService matchService) {
        this.matchQaService = matchQaService;
        this.matchService = matchService;
    }

    public record AskRequest(@NotBlank @Size(min = 1, max = 500) String question) {
    }

    /** FR-020: grounded 'Ask the match' answers from stored match data only. */
    @PostMapping("/{id}/ask")
    public Map<String, Object> ask(@PathVariable String id, @RequestBody AskRequest request) {
        matchService.getMatch(id);
        AiDtos.QaResult result = matchQaService.answer(id, request.question());
        return Map.of(
                "answer", result.answer(),
                "provider", result.provider(),
                "model", result.model(),
                "grounded", result.grounded());
    }
}
