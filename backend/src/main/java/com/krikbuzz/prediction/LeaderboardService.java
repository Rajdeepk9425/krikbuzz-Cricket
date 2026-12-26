package com.krikbuzz.prediction;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LeaderboardService {

    private final LeaderboardEntryRepository entryRepository;

    public LeaderboardService(LeaderboardEntryRepository entryRepository) {
        this.entryRepository = entryRepository;
    }

    /** Upsert the user's entry for the match and add the earned points. */
    @Transactional
    public void addPoints(String matchId, UUID userId, String userName, int points, boolean correct) {
        LeaderboardEntry entry = entryRepository.findByMatchIdAndUserId(matchId, userId)
                .orElseGet(() -> {
                    LeaderboardEntry created = new LeaderboardEntry();
                    created.setMatchId(matchId);
                    created.setUserId(userId);
                    created.setUserName(userName);
                    return created;
                });
        entry.setTotalPoints(entry.getTotalPoints() + points);
        entry.setPredictionCount(entry.getPredictionCount() + 1);
        if (correct) {
            entry.setCorrectCount(entry.getCorrectCount() + 1);
        }
        entryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<PredictionDtos.LeaderboardRow> leaderboard(String matchId) {
        List<LeaderboardEntry> entries =
                entryRepository.findByMatchIdOrderByTotalPointsDescCorrectCountDescUserNameAsc(matchId);
        int rank = 1;
        return entries.stream()
                .map(e -> new PredictionDtos.LeaderboardRow(
                        rank++,
                        e.getUserId(),
                        e.getUserName(),
                        e.getTotalPoints(),
                        e.getCorrectCount(),
                        e.getPredictionCount(),
                        accuracy(e)))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<PredictionDtos.LeaderboardRow> rankOf(String matchId, UUID userId) {
        return leaderboard(matchId).stream()
                .filter(row -> row.userId().equals(userId))
                .findFirst();
    }

    @Transactional(readOnly = true)
    public int totalPoints(String matchId, UUID userId) {
        return entryRepository.findByMatchIdAndUserId(matchId, userId)
                .map(LeaderboardEntry::getTotalPoints)
                .orElse(0);
    }

    private double accuracy(LeaderboardEntry entry) {
        if (entry.getPredictionCount() == null || entry.getPredictionCount() == 0) {
            return 0.0;
        }
        double value = 100.0 * entry.getCorrectCount() / entry.getPredictionCount();
        return Math.round(value * 10.0) / 10.0;
    }
}
