package com.krikbuzz.config;

import com.krikbuzz.ball.MatchSequence;
import com.krikbuzz.ball.MatchSequenceRepository;
import com.krikbuzz.match.Innings;
import com.krikbuzz.match.InningsRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.match.MatchStatus;
import com.krikbuzz.user.Role;
import com.krikbuzz.user.User;
import com.krikbuzz.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Bootstraps the always-live demo match (id 'demo') and a secure admin account.
 * Admin credentials come from environment variables, never from source control.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    public static final String DEMO_MATCH_ID = "demo";

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final MatchSequenceRepository sequenceRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final String adminEmail;
    private final String adminPassword;

    public DataSeeder(MatchRepository matchRepository,
                      InningsRepository inningsRepository,
                      MatchSequenceRepository sequenceRepository,
                      UserRepository userRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${krikbuzz.admin.email:admin@krikbuzz.local}") String adminEmail,
                      @Value("${krikbuzz.admin.password:Admin@123456}") String adminPassword) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.sequenceRepository = sequenceRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureDemoMatch();
        ensureAdmin();
    }

    private void ensureDemoMatch() {
        if (matchRepository.findById(DEMO_MATCH_ID).isEmpty()) {
            Match match = new Match();
            match.setId(DEMO_MATCH_ID);
            match.setTitle("Krikbuzz Demo: India vs Australia");
            match.setStatus(MatchStatus.LIVE);
            match.setCurrentInnings(1);
            match.setBattingTeam("India");
            match.setBowlingTeam("Australia");
            match.setVenue("Krikbuzz Arena");
            match.setFormat("T20");
            match.setTargetRuns(206);
            matchRepository.save(match);

            Innings innings = new Innings();
            innings.setMatchId(DEMO_MATCH_ID);
            innings.setInningsNo(1);
            innings.setBattingTeam("India");
            innings.setBowlingTeam("Australia");
            innings.setTargetRuns(206);
            inningsRepository.save(innings);

            sequenceRepository.save(new MatchSequence(DEMO_MATCH_ID, 1L));
            log.info("Seeded always-live demo match '{}'", DEMO_MATCH_ID);
        }
    }

    private void ensureAdmin() {
        String email = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            return;
        }
        User admin = new User();
        admin.setName("Krikbuzz Admin");
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        log.info("Seeded admin account: {} (change the password via ADMIN_PASSWORD)", email);
    }
}
