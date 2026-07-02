package bg.nbu.olympics.service;

import bg.nbu.olympics.dto.*;
import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CompetitionService {
    private final CompetitionRepository competitionRepository;
    private final SlalomResultRepository slalomResultRepository;
    private final BiathlonResultRepository biathlonResultRepository;

    public CompetitionService(CompetitionRepository competitionRepository,
                              SlalomResultRepository slalomResultRepository,
                              BiathlonResultRepository biathlonResultRepository) {
        this.competitionRepository = competitionRepository;
        this.slalomResultRepository = slalomResultRepository;
        this.biathlonResultRepository = biathlonResultRepository;
    }

    public List<Competition> getAllCompetitions() {
        return competitionRepository.findAll();
    }

    public Competition getCompetitionById(Long id) {
        return competitionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Competition not found with ID: " + id));
    }

    @Transactional
    public Competition createCompetition(Competition competition) {
        competition.setStatus("CREATED");
        return competitionRepository.save(competition);
    }

    @Transactional
    public Competition updateCompetition(Long id, Competition updated) {
        Competition existing = getCompetitionById(id);
        existing.setName(updated.getName());
        existing.setType(updated.getType());
        existing.setGender(updated.getGender());
        existing.setMinAge(updated.getMinAge());
        existing.setDate(updated.getDate());
        return competitionRepository.save(existing);
    }

    @Transactional
    public void deleteCompetition(Long id) {
        Competition competition = getCompetitionById(id);
        if (competition.getType() == CompetitionType.SLALOM) {
            List<SlalomResult> results = slalomResultRepository.findByCompetitionId(id);
            slalomResultRepository.deleteAll(results);
        } else {
            List<BiathlonResult> results = biathlonResultRepository.findByCompetitionId(id);
            biathlonResultRepository.deleteAll(results);
        }
        competitionRepository.delete(competition);
    }

    @Transactional
    public void resetCompetition(Long competitionId) {
        Competition competition = getCompetitionById(competitionId);
        competition.setStatus("CREATED");
        competitionRepository.save(competition);

        if (competition.getType() == CompetitionType.SLALOM) {
            List<SlalomResult> results = slalomResultRepository.findByCompetitionId(competitionId);
            for (SlalomResult result : results) {
                result.setRun1Time(null);
                result.setRun1Status("PENDING");
                result.setRun2Time(null);
                result.setRun2Status("PENDING");
                result.setRun2Qualified(false);
                result.setTotalTime(null);
                result.setFinalRank(null);
                result.setMedal("NONE");
                slalomResultRepository.save(result);
            }
        } else {
            List<BiathlonResult> results = biathlonResultRepository.findByCompetitionId(competitionId);
            for (BiathlonResult result : results) {
                result.setSkiTime(null);
                result.setMisses(null);
                result.setPenaltyTime(null);
                result.setFinalTime(null);
                result.setStatus("PENDING");
                result.setFinalRank(null);
                result.setMedal("NONE");
                biathlonResultRepository.save(result);
            }
        }
    }

    // SLALOM - INPUT RUN 1 TIMES
    @Transactional
    public List<SlalomResult> inputRun1Times(Long competitionId, List<Run1Input> inputs) {
        Competition competition = getCompetitionById(competitionId);
        if (competition.getType() != CompetitionType.SLALOM) {
            throw new IllegalArgumentException("Competition is not a Slalom competition");
        }

        // Reset Run 2, total time, final rank, medals before saving new Run 1 inputs
        List<SlalomResult> allResults = slalomResultRepository.findByCompetitionId(competitionId);
        for (SlalomResult result : allResults) {
            result.setRun2Time(null);
            result.setRun2Status("PENDING");
            result.setRun2Qualified(false);
            result.setTotalTime(null);
            result.setFinalRank(null);
            result.setMedal("NONE");
            slalomResultRepository.save(result);
        }

        List<SlalomResult> savedResults = new ArrayList<>();
        for (Run1Input input : inputs) {
            SlalomResult result = slalomResultRepository.findByCompetitionIdAndAthleteId(competitionId, input.getAthleteId())
                    .orElseThrow(() -> new IllegalArgumentException("Athlete " + input.getAthleteId() + " is not registered for this competition"));
            
            result.setRun1Time(input.getRun1Time());
            result.setRun1Status(input.getRun1Status());
            
            if (!"FINISHED".equals(input.getRun1Status())) {
                result.setRun2Time(null);
                result.setRun2Status("DNS");
                result.setRun2Qualified(false);
            }
            savedResults.add(slalomResultRepository.save(result));
        }

        competition.setStatus("RUN1_DONE");
        competitionRepository.save(competition);

        // Auto-qualify top 30
        qualifyRun2(competitionId, 30);

        return slalomResultRepository.findByCompetitionId(competitionId);
    }

    // SLALOM - QUALIFY RUN 2
    @Transactional
    public void qualifyRun2(Long competitionId, int limit) {
        List<SlalomResult> allResults = slalomResultRepository.findByCompetitionId(competitionId);
        
        List<SlalomResult> finishedRun1 = allResults.stream()
                .filter(r -> "FINISHED".equals(r.getRun1Status()))
                .sorted(Comparator.comparingDouble(SlalomResult::getRun1Time))
                .collect(Collectors.toList());

        for (SlalomResult result : allResults) {
            int finishedIndex = finishedRun1.indexOf(result);
            if (finishedIndex >= 0 && finishedIndex < limit) {
                result.setRun2Qualified(true);
                result.setRun2Status("PENDING");
            } else {
                result.setRun2Qualified(false);
                result.setRun2Status("DNS");
            }
            slalomResultRepository.save(result);
        }
    }

    // SLALOM - RUN 2 START ORDER (qualified only, slowest from Run 1 starts first)
    public List<SlalomResult> getRun2StartList(Long competitionId) {
        List<SlalomResult> allResults = slalomResultRepository.findByCompetitionId(competitionId);
        return allResults.stream()
                .filter(SlalomResult::getRun2Qualified)
                .sorted((r1, r2) -> Double.compare(r2.getRun1Time(), r1.getRun1Time())) // slowest first
                .collect(Collectors.toList());
    }

    // SLALOM - INPUT RUN 2 TIMES
    @Transactional
    public List<SlalomResult> inputRun2Times(Long competitionId, List<Run2Input> inputs) {
        Competition competition = getCompetitionById(competitionId);
        if (competition.getType() != CompetitionType.SLALOM) {
            throw new IllegalArgumentException("Competition is not a Slalom competition");
        }

        for (Run2Input input : inputs) {
            SlalomResult result = slalomResultRepository.findByCompetitionIdAndAthleteId(competitionId, input.getAthleteId())
                    .orElseThrow(() -> new IllegalArgumentException("Athlete " + input.getAthleteId() + " is not registered"));
            
            if (!result.getRun2Qualified()) {
                throw new IllegalStateException("Athlete " + result.getAthlete().getName() + " did not qualify for Run 2");
            }

            result.setRun2Time(input.getRun2Time());
            result.setRun2Status(input.getRun2Status());
            
            if ("FINISHED".equals(result.getRun1Status()) && "FINISHED".equals(input.getRun2Status())) {
                double rawTotal = result.getRun1Time() + input.getRun2Time();
                result.setTotalTime(Math.round(rawTotal * 1000.0) / 1000.0);
            } else {
                result.setTotalTime(null);
            }
            slalomResultRepository.save(result);
        }

        calculateSlalomRankings(competitionId);

        competition.setStatus("COMPLETED");
        competitionRepository.save(competition);

        return slalomResultRepository.findByCompetitionId(competitionId);
    }

    @Transactional
    private void calculateSlalomRankings(Long competitionId) {
        List<SlalomResult> allResults = slalomResultRepository.findByCompetitionId(competitionId);
        
        List<SlalomResult> finished = allResults.stream()
                .filter(r -> "FINISHED".equals(r.getRun1Status()) && "FINISHED".equals(r.getRun2Status()))
                .sorted(Comparator.comparingDouble(SlalomResult::getTotalTime))
                .collect(Collectors.toList());

        for (SlalomResult result : allResults) {
            int rankIdx = finished.indexOf(result);
            if (rankIdx >= 0) {
                int rank = rankIdx + 1;
                result.setFinalRank(rank);
                if (rank == 1) result.setMedal("GOLD");
                else if (rank == 2) result.setMedal("SILVER");
                else if (rank == 3) result.setMedal("BRONZE");
                else result.setMedal("NONE");
            } else {
                result.setFinalRank(null);
                result.setMedal("NONE");
            }
            slalomResultRepository.save(result);
        }
    }

    // BIATHLON - INPUT RESULTS
    @Transactional
    public List<BiathlonResult> inputBiathlonResults(Long competitionId, List<BiathlonInput> inputs) {
        Competition competition = getCompetitionById(competitionId);
        if (competition.getType() != CompetitionType.BIATHLON) {
            throw new IllegalArgumentException("Competition is not a Biathlon competition");
        }

        for (BiathlonInput input : inputs) {
            BiathlonResult result = biathlonResultRepository.findByCompetitionIdAndAthleteId(competitionId, input.getAthleteId())
                    .orElseThrow(() -> new IllegalArgumentException("Athlete " + input.getAthleteId() + " is not registered"));
            
            result.setStatus(input.getStatus());
            result.setSkiTime(input.getSkiTime());
            result.setMisses(input.getMisses());

            if ("FINISHED".equals(input.getStatus())) {
                double penalty = input.getMisses() * 60.0;
                result.setPenaltyTime(penalty);
                double rawFinal = input.getSkiTime() + penalty;
                result.setFinalTime(Math.round(rawFinal * 1000.0) / 1000.0);
            } else {
                result.setPenaltyTime(null);
                result.setFinalTime(null);
            }
            biathlonResultRepository.save(result);
        }

        calculateBiathlonRankings(competitionId);

        competition.setStatus("COMPLETED");
        competitionRepository.save(competition);

        return biathlonResultRepository.findByCompetitionId(competitionId);
    }

    @Transactional
    private void calculateBiathlonRankings(Long competitionId) {
        List<BiathlonResult> allResults = biathlonResultRepository.findByCompetitionId(competitionId);

        List<BiathlonResult> finished = allResults.stream()
                .filter(r -> "FINISHED".equals(r.getStatus()))
                .sorted(Comparator.comparingDouble(BiathlonResult::getFinalTime))
                .collect(Collectors.toList());

        for (BiathlonResult result : allResults) {
            int rankIdx = finished.indexOf(result);
            if (rankIdx >= 0) {
                int rank = rankIdx + 1;
                result.setFinalRank(rank);
                if (rank == 1) result.setMedal("GOLD");
                else if (rank == 2) result.setMedal("SILVER");
                else if (rank == 3) result.setMedal("BRONZE");
                else result.setMedal("NONE");
            } else {
                result.setFinalRank(null);
                result.setMedal("NONE");
            }
            biathlonResultRepository.save(result);
        }
    }
}
