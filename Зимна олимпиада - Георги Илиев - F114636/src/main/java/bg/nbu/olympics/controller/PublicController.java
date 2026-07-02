package bg.nbu.olympics.controller;

import bg.nbu.olympics.dto.CountryMedalStandings;
import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import bg.nbu.olympics.service.OlympicsService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final CompetitionRepository competitionRepository;
    private final SlalomResultRepository slalomResultRepository;
    private final BiathlonResultRepository biathlonResultRepository;
    private final AthleteRepository athleteRepository;
    private final OlympicsService olympicsService;

    public PublicController(CompetitionRepository competitionRepository,
                            SlalomResultRepository slalomResultRepository,
                            BiathlonResultRepository biathlonResultRepository,
                            AthleteRepository athleteRepository,
                            OlympicsService olympicsService) {
        this.competitionRepository = competitionRepository;
        this.slalomResultRepository = slalomResultRepository;
        this.biathlonResultRepository = biathlonResultRepository;
        this.athleteRepository = athleteRepository;
        this.olympicsService = olympicsService;
    }

    @GetMapping("/competitions")
    public List<Competition> getCompetitions() {
        return competitionRepository.findAll();
    }

    @GetMapping("/competitions/{id}")
    public Competition getCompetition(@PathVariable Long id) {
        return competitionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found"));
    }

    @GetMapping("/competitions/{id}/results")
    public Map<String, Object> getCompetitionResults(@PathVariable Long id) {
        Competition comp = competitionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found"));

        Map<String, Object> response = new HashMap<>();
        response.put("competition", comp);

        if (comp.getType() == CompetitionType.SLALOM) {
            List<SlalomResult> results = slalomResultRepository.findByCompetitionId(id);
            results.sort((r1, r2) -> {
                if (r1.getFinalRank() != null && r2.getFinalRank() != null) {
                    return Integer.compare(r1.getFinalRank(), r2.getFinalRank());
                }
                if (r1.getFinalRank() != null) return -1;
                if (r2.getFinalRank() != null) return 1;
                
                if (r1.getRun1Time() != null && r2.getRun1Time() != null) {
                    return Double.compare(r1.getRun1Time(), r2.getRun1Time());
                }
                if (r1.getRun1Time() != null) return -1;
                if (r2.getRun1Time() != null) return 1;
                return 0;
            });
            response.put("results", results);
        } else {
            List<BiathlonResult> results = biathlonResultRepository.findByCompetitionId(id);
            results.sort((r1, r2) -> {
                if (r1.getFinalRank() != null && r2.getFinalRank() != null) {
                    return Integer.compare(r1.getFinalRank(), r2.getFinalRank());
                }
                if (r1.getFinalRank() != null) return -1;
                if (r2.getFinalRank() != null) return 1;

                if (r1.getFinalTime() != null && r2.getFinalTime() != null) {
                    return Double.compare(r1.getFinalTime(), r2.getFinalTime());
                }
                if (r1.getFinalTime() != null) return -1;
                if (r2.getFinalTime() != null) return 1;
                return 0;
            });
            response.put("results", results);
        }

        return response;
    }

    @GetMapping("/competitions/{id}/registrations")
    public List<Map<String, Object>> getRegisteredAthletes(@PathVariable Long id) {
        Competition comp = competitionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found"));

        if (comp.getType() == CompetitionType.SLALOM) {
            return slalomResultRepository.findByCompetitionId(id).stream()
                    .map(r -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("athlete", r.getAthlete());
                        map.put("approved", r.isApproved());
                        return map;
                    })
                    .collect(Collectors.toList());
        } else {
            return biathlonResultRepository.findByCompetitionId(id).stream()
                    .map(r -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("athlete", r.getAthlete());
                        map.put("approved", r.isApproved());
                        return map;
                    })
                    .collect(Collectors.toList());
        }
    }

    @GetMapping("/standings")
    public List<CountryMedalStandings> getMedalStandings() {
        return olympicsService.getCountryMedalStandings();
    }

    @GetMapping("/statistics")
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("averageAge", Math.round(olympicsService.getAverageAgeOfParticipants() * 10.0) / 10.0);
        stats.put("youngestMedalist", olympicsService.getYoungestMedalist());
        stats.put("oldestMedalist", olympicsService.getOldestMedalist());
        stats.put("totalAthletes", athleteRepository.count());
        stats.put("totalCompetitions", competitionRepository.count());
        return stats;
    }
}
