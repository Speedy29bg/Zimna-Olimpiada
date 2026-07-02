package bg.nbu.olympics.repository;

import bg.nbu.olympics.model.Athlete;
import bg.nbu.olympics.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AthleteRepository extends JpaRepository<Athlete, Long> {
    Optional<Athlete> findByUser(User user);
    Optional<Athlete> findByUserUsername(String username);
}
