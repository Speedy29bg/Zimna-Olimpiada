package bg.nbu.olympics.service;

import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.time.LocalDate;
import java.time.Period;

@Service
public class AthleteService {
    private final AthleteRepository athleteRepository;
    private final CompetitionRepository competitionRepository;
    private final SlalomResultRepository slalomResultRepository;
    private final BiathlonResultRepository biathlonResultRepository;
    private final UserService userService;

    public AthleteService(AthleteRepository athleteRepository,
                          CompetitionRepository competitionRepository,
                          SlalomResultRepository slalomResultRepository,
                          BiathlonResultRepository biathlonResultRepository,
                          UserService userService) {
        this.athleteRepository = athleteRepository;
        this.competitionRepository = competitionRepository;
        this.slalomResultRepository = slalomResultRepository;
        this.biathlonResultRepository = biathlonResultRepository;
        this.userService = userService;
    }

    public List<Athlete> getAllAthletes() {
        return athleteRepository.findAll();
    }

    public Athlete getAthleteById(Long id) {
        return athleteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Athlete not found with ID: " + id));
    }

    @Transactional
    public Athlete createAthlete(Athlete athlete, String username, String password) {
        if (athlete.getDateOfBirth() == null) {
            throw new IllegalArgumentException("Date of birth is required");
        }
        if (username != null && !username.isBlank()) {
            User user = userService.registerUser(username, password, "ROLE_ATHLETE");
            athlete.setUser(user);
        }
        return athleteRepository.save(athlete);
    }

    @Transactional
    public Athlete updateAthlete(Long id, Athlete updated) {
        Athlete existing = getAthleteById(id);
        existing.setName(updated.getName());
        existing.setCountry(updated.getCountry());
        existing.setGender(updated.getGender());
        existing.setDateOfBirth(updated.getDateOfBirth());
        return athleteRepository.save(existing);
    }

    @Transactional
    public void deleteAthlete(Long id) {
        Athlete athlete = getAthleteById(id);
        slalomResultRepository.deleteByAthleteId(id);
        biathlonResultRepository.deleteByAthleteId(id);
        athleteRepository.delete(athlete);
    }

    @Transactional
    public void unregisterFromCompetition(Long athleteId, Long competitionId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found with ID: " + competitionId));

        if (!"CREATED".equals(competition.getStatus())) {
            throw new IllegalStateException("Cannot unregister. Competition is already in progress or completed.");
        }

        if (competition.getType() == CompetitionType.SLALOM) {
            SlalomResult result = slalomResultRepository.findByCompetitionIdAndAthleteId(competitionId, athleteId)
                    .orElseThrow(() -> new IllegalArgumentException("Athlete is not registered for this competition."));
            slalomResultRepository.delete(result);
        } else {
            BiathlonResult result = biathlonResultRepository.findByCompetitionIdAndAthleteId(competitionId, athleteId)
                    .orElseThrow(() -> new IllegalArgumentException("Athlete is not registered for this competition."));
            biathlonResultRepository.delete(result);
        }
    }

    @Transactional
    public Object registerForCompetition(Long athleteId, Long competitionId) {
        return registerForCompetition(athleteId, competitionId, true);
    }

    @Transactional
    public Object registerForCompetition(Long athleteId, Long competitionId, boolean approved) {
        Athlete athlete = getAthleteById(athleteId);
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found with ID: " + competitionId));

        if (!"CREATED".equals(competition.getStatus())) {
            throw new IllegalStateException("Cannot register. Competition is already in progress or completed.");
        }

        if (athlete.getGender() != competition.getGender()) {
            throw new IllegalArgumentException("Gender category does not match. Athlete is " + athlete.getGender() +
                    " but competition is for " + competition.getGender());
        }

        int age = athlete.getAgeAt(competition.getDate());
        if (age < competition.getMinAge()) {
            throw new IllegalArgumentException("Athlete is too young. Minimum age is " + competition.getMinAge() +
                    " but athlete is " + age + " years old.");
        }

        if (competition.getType() == CompetitionType.SLALOM) {
            if (slalomResultRepository.existsByCompetitionIdAndAthleteId(competitionId, athleteId)) {
                throw new IllegalStateException("Athlete is already registered for this competition.");
            }
            SlalomResult result = new SlalomResult(competition, athlete);
            result.setApproved(approved);
            return slalomResultRepository.save(result);
        } else {
            if (biathlonResultRepository.existsByCompetitionIdAndAthleteId(competitionId, athleteId)) {
                throw new IllegalStateException("Athlete is already registered for this competition.");
            }
            BiathlonResult result = new BiathlonResult(competition, athlete);
            result.setApproved(approved);
            return biathlonResultRepository.save(result);
        }
    }

    @Transactional
    public void approveRegistration(Long athleteId, Long competitionId) {
        Competition competition = competitionRepository.findById(competitionId)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found with ID: " + competitionId));

        if (!"CREATED".equals(competition.getStatus())) {
            throw new IllegalStateException("Cannot approve registration. Competition is already in progress or completed.");
        }

        if (competition.getType() == CompetitionType.SLALOM) {
            SlalomResult result = slalomResultRepository.findByCompetitionIdAndAthleteId(competitionId, athleteId)
                    .orElseThrow(() -> new IllegalArgumentException("Registration not found."));
            result.setApproved(true);
            slalomResultRepository.save(result);
        } else {
            BiathlonResult result = biathlonResultRepository.findByCompetitionIdAndAthleteId(competitionId, athleteId)
                    .orElseThrow(() -> new IllegalArgumentException("Registration not found."));
            result.setApproved(true);
            biathlonResultRepository.save(result);
        }
    }
}
