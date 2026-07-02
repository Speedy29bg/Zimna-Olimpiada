package bg.nbu.olympics.repository;

import bg.nbu.olympics.model.BiathlonResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BiathlonResultRepository extends JpaRepository<BiathlonResult, Long> {
    List<BiathlonResult> findByCompetitionId(Long competitionId);
    Optional<BiathlonResult> findByCompetitionIdAndAthleteId(Long competitionId, Long athleteId);
    boolean existsByCompetitionIdAndAthleteId(Long competitionId, Long athleteId);
    void deleteByAthleteId(Long athleteId);
}
