package bg.nbu.olympics.controller;

import bg.nbu.olympics.model.Athlete;
import bg.nbu.olympics.model.User;
import bg.nbu.olympics.repository.UserRepository;
import bg.nbu.olympics.service.AthleteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AthleteController {
    private final AthleteService athleteService;
    private final UserRepository userRepository;

    public AthleteController(AthleteService athleteService, UserRepository userRepository) {
        this.athleteService = athleteService;
        this.userRepository = userRepository;
    }

    // ADMIN: Get all athletes
    @GetMapping("/athletes")
    public List<Athlete> getAllAthletes() {
        return athleteService.getAllAthletes();
    }

    // ADMIN: Get athlete by ID
    @GetMapping("/athletes/{id}")
    public Athlete getAthleteById(@PathVariable Long id) {
        return athleteService.getAthleteById(id);
    }

    // ADMIN: Create athlete with optional login credentials
    @PostMapping("/athletes")
    public Athlete createAthlete(@Valid @RequestBody Athlete athlete,
                                 @RequestParam(required = false) String username,
                                 @RequestParam(required = false) String password) {
        return athleteService.createAthlete(athlete, username, password);
    }

    // ADMIN: Update athlete
    @PutMapping("/athletes/{id}")
    public Athlete updateAthlete(@PathVariable Long id, @Valid @RequestBody Athlete athlete) {
        return athleteService.updateAthlete(id, athlete);
    }

    // ADMIN: Delete athlete
    @DeleteMapping("/athletes/{id}")
    public ResponseEntity<Void> deleteAthlete(@PathVariable Long id) {
        athleteService.deleteAthlete(id);
        return ResponseEntity.ok().build();
    }

    // ATHLETE: Get own profile
    @GetMapping("/athletes/me")
    public ResponseEntity<Athlete> getMyProfile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByUsername(auth.getName())
                .flatMap(u -> athleteService.getAllAthletes().stream()
                        .filter(a -> a.getUser() != null && a.getUser().getId().equals(u.getId()))
                        .findFirst())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ATHLETE: Edit own profile
    @PutMapping("/athletes/me")
    public ResponseEntity<Athlete> updateMyProfile(@Valid @RequestBody Athlete updated) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Athlete myAthlete = athleteService.getAllAthletes().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUsername().equals(auth.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Profile not found"));

        return ResponseEntity.ok(athleteService.updateAthlete(myAthlete.getId(), updated));
    }

    // ATHLETE: Delete own profile and account
    @DeleteMapping("/athletes/me")
    public ResponseEntity<Void> deleteMyProfile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Athlete myAthlete = athleteService.getAllAthletes().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUsername().equals(auth.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Profile not found"));

        athleteService.deleteAthlete(myAthlete.getId());
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok().build();
    }

    // ATHLETE & ADMIN: Register for competition
    @PostMapping("/registrations")
    public ResponseEntity<Object> registerForCompetition(@RequestBody Map<String, Long> payload) {
        Long athleteId = payload.get("athleteId");
        Long competitionId = payload.get("competitionId");
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        
        if (!isAdmin) {
            Athlete myAthlete = athleteService.getAllAthletes().stream()
                    .filter(a -> a.getUser() != null && a.getUser().getUsername().equals(auth.getName()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Profile not found"));
            
            if (!myAthlete.getId().equals(athleteId)) {
                return ResponseEntity.status(403).body("You can only register yourself for competitions.");
            }
        }

        try {
            Object result = athleteService.registerForCompetition(athleteId, competitionId, isAdmin);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // ADMIN: Approve registration for competition
    @PutMapping("/competitions/{competitionId}/registrations/{athleteId}/approve")
    public ResponseEntity<Object> approveRegistration(@PathVariable Long competitionId, @PathVariable Long athleteId) {
        try {
            athleteService.approveRegistration(athleteId, competitionId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // ADMIN: Unregister athlete from competition
    @DeleteMapping("/competitions/{competitionId}/registrations/{athleteId}")
    public ResponseEntity<Object> unregisterAthlete(@PathVariable Long competitionId, @PathVariable Long athleteId) {
        try {
            athleteService.unregisterFromCompetition(athleteId, competitionId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
