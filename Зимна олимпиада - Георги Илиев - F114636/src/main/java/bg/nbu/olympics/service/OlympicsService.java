package bg.nbu.olympics.service;

import bg.nbu.olympics.dto.CountryMedalStandings;
import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OlympicsService {
    private final SlalomResultRepository slalomResultRepository;
    private final BiathlonResultRepository biathlonResultRepository;
    private final AthleteRepository athleteRepository;

    public OlympicsService(SlalomResultRepository slalomResultRepository,
                           BiathlonResultRepository biathlonResultRepository,
                           AthleteRepository athleteRepository) {
        this.slalomResultRepository = slalomResultRepository;
        this.biathlonResultRepository = biathlonResultRepository;
        this.athleteRepository = athleteRepository;
    }

    // Country medal standings
    public List<CountryMedalStandings> getCountryMedalStandings() {
        Map<String, CountryMedalStandings> standingsMap = new HashMap<>();

        // Aggregate Slalom Medals
        List<SlalomResult> slalomResults = slalomResultRepository.findAll();
        for (SlalomResult r : slalomResults) {
            String medal = r.getMedal();
            if (r.isApproved() && medal != null && !"NONE".equals(medal)) {
                String country = r.getAthlete().getCountry();
                CountryMedalStandings cms = standingsMap.computeIfAbsent(country, k -> new CountryMedalStandings(k, 0, 0, 0));
                if ("GOLD".equals(medal)) cms.setGold(cms.getGold() + 1);
                else if ("SILVER".equals(medal)) cms.setSilver(cms.getSilver() + 1);
                else if ("BRONZE".equals(medal)) cms.setBronze(cms.getBronze() + 1);
            }
        }

        // Aggregate Biathlon Medals
        List<BiathlonResult> biathlonResults = biathlonResultRepository.findAll();
        for (BiathlonResult r : biathlonResults) {
            String medal = r.getMedal();
            if (r.isApproved() && medal != null && !"NONE".equals(medal)) {
                String country = r.getAthlete().getCountry();
                CountryMedalStandings cms = standingsMap.computeIfAbsent(country, k -> new CountryMedalStandings(k, 0, 0, 0));
                if ("GOLD".equals(medal)) cms.setGold(cms.getGold() + 1);
                else if ("SILVER".equals(medal)) cms.setSilver(cms.getSilver() + 1);
                else if ("BRONZE".equals(medal)) cms.setBronze(cms.getBronze() + 1);
            }
        }

        // Sort by Gold desc, Silver desc, Bronze desc, country name asc
        return standingsMap.values().stream()
                .sorted((c1, c2) -> {
                    if (c2.getGold() != c1.getGold()) return Long.compare(c2.getGold(), c1.getGold());
                    if (c2.getSilver() != c1.getSilver()) return Long.compare(c2.getSilver(), c1.getSilver());
                    if (c2.getBronze() != c1.getBronze()) return Long.compare(c2.getBronze(), c1.getBronze());
                    return c1.getCountry().compareTo(c2.getCountry());
                })
                .collect(Collectors.toList());
    }

    // Average age of participants
    public double getAverageAgeOfParticipants() {
        Set<Athlete> participants = new HashSet<>();
        slalomResultRepository.findAll().stream()
                .filter(SlalomResult::isApproved)
                .forEach(r -> participants.add(r.getAthlete()));
        biathlonResultRepository.findAll().stream()
                .filter(BiathlonResult::isApproved)
                .forEach(r -> participants.add(r.getAthlete()));

        if (participants.isEmpty()) {
            List<Athlete> allAthletes = athleteRepository.findAll();
            if (allAthletes.isEmpty()) return 0.0;
            return allAthletes.stream()
                    .mapToInt(a -> Period.between(a.getDateOfBirth(), LocalDate.now()).getYears())
                    .average()
                    .orElse(0.0);
        }

        return participants.stream()
                .mapToInt(a -> Period.between(a.getDateOfBirth(), LocalDate.now()).getYears())
                .average()
                .orElse(0.0);
    }

    // Youngest medalist
    public Athlete getYoungestMedalist() {
        List<Athlete> medalists = getMedalists();
        if (medalists.isEmpty()) return null;

        return medalists.stream()
                .max(Comparator.comparing(Athlete::getDateOfBirth))
                .orElse(null);
    }

    // Oldest medalist
    public Athlete getOldestMedalist() {
        List<Athlete> medalists = getMedalists();
        if (medalists.isEmpty()) return null;

        return medalists.stream()
                .min(Comparator.comparing(Athlete::getDateOfBirth))
                .orElse(null);
    }

    private List<Athlete> getMedalists() {
        Set<Athlete> medalists = new HashSet<>();

        slalomResultRepository.findAll().stream()
                .filter(r -> r.isApproved() && r.getMedal() != null && !"NONE".equals(r.getMedal()))
                .forEach(r -> medalists.add(r.getAthlete()));

        biathlonResultRepository.findAll().stream()
                .filter(r -> r.isApproved() && r.getMedal() != null && !"NONE".equals(r.getMedal()))
                .forEach(r -> medalists.add(r.getAthlete()));

        return new ArrayList<>(medalists);
    }
}
