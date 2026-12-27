package com.krikbuzz.match;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class MatchDtos {

    private MatchDtos() {
    }

    public record MatchSummary(
            String id,
            String title,
            String status,
            String format,
            String venue,
            String battingTeam,
            String bowlingTeam,
            int currentInnings,
            Integer targetRuns,
            Score score) {
    }

    public record Score(
            String team,
            int runs,
            int wickets,
            String overs,
            double runRate) {
    }

    public record MatchCreateRequest(
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 64) String battingTeam,
            @NotBlank @Size(max = 64) String bowlingTeam,
            @Size(max = 255) String venue,
            @NotBlank @Size(max = 32) String format,
            Integer targetRuns) {
    }
}
