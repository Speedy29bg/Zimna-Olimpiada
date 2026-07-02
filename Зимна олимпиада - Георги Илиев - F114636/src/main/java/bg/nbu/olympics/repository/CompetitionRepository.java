package bg.nbu.olympics.repository;

import bg.nbu.olympics.model.Competition;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetitionRepository extends JpaRepository<Competition, Long> {
}
