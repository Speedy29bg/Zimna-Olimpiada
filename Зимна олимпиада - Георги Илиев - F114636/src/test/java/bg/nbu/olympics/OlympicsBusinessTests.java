package bg.nbu.olympics;

import bg.nbu.olympics.dto.*;
import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import bg.nbu.olympics.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class OlympicsBusinessTests {

    @Autowired
    private AthleteService athleteService;

    @Autowired
    private CompetitionService competitionService;

    @Autowired
    private OlympicsService olympicsService;

    @Autowired
    private AthleteRepository athleteRepository;

    @Autowired
    private CompetitionRepository competitionRepository;

    @Autowired
    private SlalomResultRepository slalomResultRepository;

    @Autowired
    private BiathlonResultRepository biathlonResultRepository;

    private Athlete athleteMale;
    private Athlete athleteFemale;
    private Athlete athleteYoung;
    private Competition slalomMen;
    private Competition biathlonMen;

    @BeforeEach
    public void setUp() {
        slalomResultRepository.deleteAll();
        biathlonResultRepository.deleteAll();
        competitionRepository.deleteAll();
        athleteRepository.deleteAll();

        // Seed basic athletes
        athleteMale = athleteRepository.save(new Athlete("John Doe", "USA", Gender.MALE, LocalDate.of(1995, 5, 10), null));
        athleteFemale = athleteRepository.save(new Athlete("Jane Doe", "Norway", Gender.FEMALE, LocalDate.of(1996, 6, 12), null));
        athleteYoung = athleteRepository.save(new Athlete("Baby Athlete", "Bulgaria", Gender.MALE, LocalDate.of(2015, 1, 1), null));

        // Seed basic competitions
        slalomMen = competitionRepository.save(new Competition("Men's Slalom Test", CompetitionType.SLALOM, Gender.MALE, 16, LocalDate.of(2026, 2, 1)));
        biathlonMen = competitionRepository.save(new Competition("Men's Biathlon Test", CompetitionType.BIATHLON, Gender.MALE, 18, LocalDate.of(2026, 2, 2)));
    }

    // SCENARIO 1: REGISTRATION (BEST & WORST CASES)
    @Test
    public void testRegistrationScenarios() {
        // BEST CASE: Meets gender category and age requirements
        assertNotNull(athleteService.registerForCompetition(athleteMale.getId(), slalomMen.getId()));

        // WORST CASE: Gender mismatch
        assertThrows(IllegalArgumentException.class, () -> {
            athleteService.registerForCompetition(athleteFemale.getId(), slalomMen.getId());
        });

        // WORST CASE: Too young (Athlete is 11, min age is 16)
        assertThrows(IllegalArgumentException.class, () -> {
            athleteService.registerForCompetition(athleteYoung.getId(), slalomMen.getId());
        });

        // WORST CASE: Duplicate registration
        assertThrows(IllegalStateException.class, () -> {
            athleteService.registerForCompetition(athleteMale.getId(), slalomMen.getId());
        });

        // WORST CASE: Registering for a competition that is already in progress/completed
        slalomMen.setStatus("RUN1_DONE");
        competitionRepository.save(slalomMen);
        assertThrows(IllegalStateException.class, () -> {
            athleteService.registerForCompetition(athleteYoung.getId(), slalomMen.getId());
        });
    }

    // SCENARIO 2: SLALOM RUN 1 & QUALIFICATIONS (BEST & WORST CASES)
    @Test
    public void testSlalomRun1QualificationScenarios() {
        // Register 4 athletes
        Athlete a1 = athleteRepository.save(new Athlete("Athlete 1", "USA", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        Athlete a2 = athleteRepository.save(new Athlete("Athlete 2", "Norway", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        Athlete a3 = athleteRepository.save(new Athlete("Athlete 3", "Bulgaria", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        Athlete a4 = athleteRepository.save(new Athlete("Athlete 4", "France", Gender.MALE, LocalDate.of(1990, 1, 1), null));

        athleteService.registerForCompetition(a1.getId(), slalomMen.getId());
        athleteService.registerForCompetition(a2.getId(), slalomMen.getId());
        athleteService.registerForCompetition(a3.getId(), slalomMen.getId());
        athleteService.registerForCompetition(a4.getId(), slalomMen.getId());

        // WORST CASE: Some athletes DNF/DNS in Run 1
        List<Run1Input> run1Inputs = Arrays.asList(
                new Run1Input(a1.getId(), 50.0, "FINISHED"),
                new Run1Input(a2.getId(), 0.0, "DNF"), // Did not finish
                new Run1Input(a3.getId(), 0.0, "DNS"), // Did not start
                new Run1Input(a4.getId(), 55.0, "FINISHED")
        );
        competitionService.inputRun1Times(slalomMen.getId(), run1Inputs);

        // Qualify up to top 3
        competitionService.qualifyRun2(slalomMen.getId(), 3);

        SlalomResult r1 = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a1.getId()).get();
        SlalomResult r2 = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a2.getId()).get();
        SlalomResult r3 = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a3.getId()).get();
        SlalomResult r4 = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a4.getId()).get();

        // ONLY FINISHED athletes should qualify
        assertTrue(r1.getRun2Qualified());
        assertFalse(r2.getRun2Qualified());
        assertFalse(r3.getRun2Qualified());
        assertTrue(r4.getRun2Qualified());

        // Start list for Run 2 should only include qualified, in reverse order (slowest first: a4 (55.0) -> a1 (50.0))
        List<SlalomResult> startList = competitionService.getRun2StartList(slalomMen.getId());
        assertEquals(2, startList.size());
        assertEquals(a4.getId(), startList.get(0).getAthlete().getId());
        assertEquals(a1.getId(), startList.get(1).getAthlete().getId());
    }

    // SCENARIO 3: SLALOM RUN 2 & FINAL RANKINGS (BEST & WORST CASES)
    @Test
    public void testSlalomRun2Scenarios() {
        Athlete a1 = athleteRepository.save(new Athlete("Athlete 1", "USA", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        Athlete a2 = athleteRepository.save(new Athlete("Athlete 2", "Norway", Gender.MALE, LocalDate.of(1990, 1, 1), null));

        athleteService.registerForCompetition(a1.getId(), slalomMen.getId());
        athleteService.registerForCompetition(a2.getId(), slalomMen.getId());
        athleteService.registerForCompetition(athleteMale.getId(), slalomMen.getId()); // register athleteMale BEFORE run 1

        // Run 1 times
        competitionService.inputRun1Times(slalomMen.getId(), Arrays.asList(
                new Run1Input(a1.getId(), 50.0, "FINISHED"),
                new Run1Input(a2.getId(), 52.0, "FINISHED")
        ));
        competitionService.qualifyRun2(slalomMen.getId(), 2);

        // WORST CASE: Unqualified athlete tries to submit time (athleteMale did not run Run 1)
        assertThrows(IllegalStateException.class, () -> {
            competitionService.inputRun2Times(slalomMen.getId(), Collections.singletonList(
                    new Run2Input(athleteMale.getId(), 48.0, "FINISHED")
            ));
        });

        // WORST CASE: Qualified athlete DNF in Run 2
        competitionService.inputRun2Times(slalomMen.getId(), Arrays.asList(
                new Run2Input(a1.getId(), 49.0, "FINISHED"), // total = 99.0
                new Run2Input(a2.getId(), 0.0, "DNF")        // DNF (should not be ranked)
        ));

        SlalomResult r1 = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a1.getId()).get();
        SlalomResult r2 = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a2.getId()).get();

        // a1 should be 1st (Gold)
        assertEquals(1, r1.getFinalRank());
        assertEquals("GOLD", r1.getMedal());
        assertEquals(99.0, r1.getTotalTime());

        // a2 should have no rank, totalTime should be null, medal should be NONE
        assertNull(r2.getFinalRank());
        assertNull(r2.getTotalTime());
        assertEquals("NONE", r2.getMedal());
    }

    // SCENARIO 4: BIATHLON RESULTS & PENALTIES (BEST & WORST CASES)
    @Test
    public void testBiathlonScenarios() {
        Athlete a1 = athleteRepository.save(new Athlete("Biathlete 1", "USA", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        Athlete a2 = athleteRepository.save(new Athlete("Biathlete 2", "Norway", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        Athlete a3 = athleteRepository.save(new Athlete("Biathlete 3", "Bulgaria", Gender.MALE, LocalDate.of(1990, 1, 1), null));

        athleteService.registerForCompetition(a1.getId(), biathlonMen.getId());
        athleteService.registerForCompetition(a2.getId(), biathlonMen.getId());
        athleteService.registerForCompetition(a3.getId(), biathlonMen.getId()); // register a3 BEFORE biathlon results are entered

        // BEST CASE: Johannes wins with zero misses
        // WORST CASE: Henrik misses 4 shots (+240 seconds penalty)
        // WORST CASE: Biathlete 3 DNF (not ranked)
        competitionService.inputBiathlonResults(biathlonMen.getId(), Arrays.asList(
                new BiathlonInput(a1.getId(), 1200.0, 4, "FINISHED"), // final = 1200 + 240 = 1440
                new BiathlonInput(a2.getId(), 1250.0, 0, "FINISHED"), // final = 1250 + 0 = 1250 (Gold!)
                new BiathlonInput(a3.getId(), 0.0, 0, "DNF")          // DNF (not ranked)
        ));

        BiathlonResult r1 = biathlonResultRepository.findByCompetitionIdAndAthleteId(biathlonMen.getId(), a1.getId()).get();
        BiathlonResult r2 = biathlonResultRepository.findByCompetitionIdAndAthleteId(biathlonMen.getId(), a2.getId()).get();
        BiathlonResult r3 = biathlonResultRepository.findByCompetitionIdAndAthleteId(biathlonMen.getId(), a3.getId()).get();

        assertEquals(240.0, r1.getPenaltyTime());
        assertEquals(1440.0, r1.getFinalTime());
        assertEquals(2, r1.getFinalRank());
        assertEquals("SILVER", r1.getMedal());

        assertEquals(0.0, r2.getPenaltyTime());
        assertEquals(1250.0, r2.getFinalTime());
        assertEquals(1, r2.getFinalRank());
        assertEquals("GOLD", r2.getMedal());

        assertNull(r3.getFinalRank());
        assertNull(r3.getFinalTime());
        assertEquals("NONE", r3.getMedal());
    }

    // SCENARIO 5: STATS UPDATE ON PROFILE DELETION (WORST/EDGE CASE)
    @Test
    public void testProfileDeletionUpdatesStats() {
        Athlete a1 = athleteRepository.save(new Athlete("A1", "USA", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        athleteService.registerForCompetition(a1.getId(), biathlonMen.getId());

        competitionService.inputBiathlonResults(biathlonMen.getId(), Collections.singletonList(
                new BiathlonInput(a1.getId(), 1200.0, 0, "FINISHED") // Gold medal for USA
        ));

        // USA has 1 gold medal
        List<CountryMedalStandings> standingsBefore = olympicsService.getCountryMedalStandings();
        assertEquals(1, standingsBefore.size());
        assertEquals("USA", standingsBefore.get(0).getCountry());
        assertEquals(1, standingsBefore.get(0).getGold());

        // Now, the athlete is deleted (e.g. withdraws or deletes account)
        athleteService.deleteAthlete(a1.getId());

        // Medal standings should now be empty!
        List<CountryMedalStandings> standingsAfter = olympicsService.getCountryMedalStandings();
        assertTrue(standingsAfter.isEmpty());

        // Average age should fall back to remaining athletes or 0
        double avgAge = olympicsService.getAverageAgeOfParticipants();
        assertEquals(24.0, Math.round(avgAge));
    }

    // SCENARIO 6: UNREGISTERING AND RESETTING COMPETITIONS
    @Test
    public void testUnregisterAndReset() {
        Athlete a1 = athleteRepository.save(new Athlete("Unregister Test Athlete", "Bulgaria", Gender.MALE, LocalDate.of(1990, 1, 1), null));
        
        // Register athlete
        assertNotNull(athleteService.registerForCompetition(a1.getId(), slalomMen.getId()));
        assertTrue(slalomResultRepository.existsByCompetitionIdAndAthleteId(slalomMen.getId(), a1.getId()));

        // Unregister athlete
        athleteService.unregisterFromCompetition(a1.getId(), slalomMen.getId());
        assertFalse(slalomResultRepository.existsByCompetitionIdAndAthleteId(slalomMen.getId(), a1.getId()));

        // Re-register and input some results
        athleteService.registerForCompetition(a1.getId(), slalomMen.getId());
        competitionService.inputRun1Times(slalomMen.getId(), Collections.singletonList(
                new Run1Input(a1.getId(), 51.5, "FINISHED")
        ));
        
        SlalomResult r = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a1.getId()).get();
        assertEquals(51.5, r.getRun1Time());
        assertEquals("RUN1_DONE", slalomMen.getStatus());

        // Reset competition
        competitionService.resetCompetition(slalomMen.getId());
        
        // Verify competition is CREATED
        assertEquals("CREATED", slalomMen.getStatus());
        
        // Verify results are cleared
        SlalomResult rAfterReset = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), a1.getId()).get();
        assertNull(rAfterReset.getRun1Time());
        assertEquals("PENDING", rAfterReset.getRun1Status());
        assertFalse(rAfterReset.getRun2Qualified());
    }


    @Test
    public void testAthleteRegistrationApproval() {
        Athlete athlete = athleteRepository.save(new Athlete("Pending Athlete", "Bulgaria", Gender.MALE, LocalDate.of(1995, 1, 1), null));

        Object reg = athleteService.registerForCompetition(athlete.getId(), slalomMen.getId(), false);
        assertNotNull(reg);

        SlalomResult slalomResult = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), athlete.getId()).get();
        assertFalse(slalomResult.isApproved());

        assertEquals(25.75, olympicsService.getAverageAgeOfParticipants(), 0.5);

        athleteService.approveRegistration(athlete.getId(), slalomMen.getId());

        slalomResult = slalomResultRepository.findByCompetitionIdAndAthleteId(slalomMen.getId(), athlete.getId()).get();
        assertTrue(slalomResult.isApproved());

        assertEquals(31.0, Math.round(olympicsService.getAverageAgeOfParticipants()));
    }
}
