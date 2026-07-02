package bg.nbu.olympics.config;

import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import bg.nbu.olympics.service.AthleteService;
import bg.nbu.olympics.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalDate;

@Component
public class DatabaseSeeder implements CommandLineRunner {
    private final UserRepository userRepository;
    private final CompetitionRepository competitionRepository;
    private final UserService userService;
    private final AthleteService athleteService;

    public DatabaseSeeder(UserRepository userRepository,
                          CompetitionRepository competitionRepository,
                          UserService userService,
                          AthleteService athleteService) {
        this.userRepository = userRepository;
        this.competitionRepository = competitionRepository;
        this.userService = userService;
        this.athleteService = athleteService;
    }

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Seed admin
        userService.registerUser("admin", "admin123", "ROLE_ADMIN");

        // 2. Seed athletes and user accounts
        Athlete a1 = new Athlete("Henrik Kristoffersen", "Norway", Gender.MALE, LocalDate.of(1994, 7, 2), null);
        athleteService.createAthlete(a1, "henrik", "pass123");

        Athlete a2 = new Athlete("Mikaela Shiffrin", "USA", Gender.FEMALE, LocalDate.of(1995, 3, 13), null);
        athleteService.createAthlete(a2, "mikaela", "pass123");

        Athlete a3 = new Athlete("Johannes Thingnes Boe", "Norway", Gender.MALE, LocalDate.of(1993, 5, 16), null);
        athleteService.createAthlete(a3, "johannes", "pass123");

        Athlete a4 = new Athlete("Albert Popov", "Bulgaria", Gender.MALE, LocalDate.of(1997, 8, 8), null);
        athleteService.createAthlete(a4, "albert", "pass123");

        Athlete a5 = new Athlete("Petra Vlhova", "Slovakia", Gender.FEMALE, LocalDate.of(1995, 6, 27), null);
        athleteService.createAthlete(a5, "petra", "pass123");

        Athlete a6 = new Athlete("Tiril Eckhoff", "Norway", Gender.FEMALE, LocalDate.of(1990, 5, 21), null);
        athleteService.createAthlete(a6, "tiril", "pass123");

        Athlete a7 = new Athlete("Quentin Fillon Maillet", "France", Gender.MALE, LocalDate.of(1992, 8, 16), null);
        athleteService.createAthlete(a7, "quentin", "pass123");

        // 3. Seed Competitions
        Competition c1 = new Competition("Men's Slalom", CompetitionType.SLALOM, Gender.MALE, 16, LocalDate.of(2026, 2, 10));
        competitionRepository.save(c1);

        Competition c2 = new Competition("Women's Slalom", CompetitionType.SLALOM, Gender.FEMALE, 16, LocalDate.of(2026, 2, 12));
        competitionRepository.save(c2);

        Competition c3 = new Competition("Men's 10km Sprint Biathlon", CompetitionType.BIATHLON, Gender.MALE, 18, LocalDate.of(2026, 2, 14));
        competitionRepository.save(c3);

        Competition c4 = new Competition("Women's 7.5km Sprint Biathlon", CompetitionType.BIATHLON, Gender.FEMALE, 18, LocalDate.of(2026, 2, 15));
        competitionRepository.save(c4);

        // 4. Pre-register athletes for competitions
        athleteService.registerForCompetition(a1.getId(), c1.getId());
        athleteService.registerForCompetition(a4.getId(), c1.getId());
        athleteService.registerForCompetition(a3.getId(), c1.getId());

        athleteService.registerForCompetition(a2.getId(), c2.getId());
        athleteService.registerForCompetition(a5.getId(), c2.getId());
        athleteService.registerForCompetition(a6.getId(), c2.getId());

        athleteService.registerForCompetition(a3.getId(), c3.getId());
        athleteService.registerForCompetition(a1.getId(), c3.getId());
        athleteService.registerForCompetition(a7.getId(), c3.getId());

        athleteService.registerForCompetition(a6.getId(), c4.getId());
        athleteService.registerForCompetition(a2.getId(), c4.getId());
    }
}
