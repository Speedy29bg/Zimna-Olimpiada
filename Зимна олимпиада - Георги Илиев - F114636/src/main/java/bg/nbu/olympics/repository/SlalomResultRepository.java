package bg.nbu.olympics.repository;

import bg.nbu.olympics.model.SlalomResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SlalomResultRepository extends JpaRepository<SlalomResult, Long> {
    List<SlalomResult> findByCompetitionId(Long competitionId);
    Optional<SlalomResult> findByCompetitionIdAndAthleteId(Long competitionId, Long athleteId);
    boolean existsByCompetitionIdAndAthleteId(Long competitionId, Long athleteId);
    void deleteByAthleteId(Long athleteId);
}
