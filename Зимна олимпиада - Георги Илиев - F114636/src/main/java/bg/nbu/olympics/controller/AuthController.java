package bg.nbu.olympics.controller;

import bg.nbu.olympics.repository.AthleteRepository;
import bg.nbu.olympics.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository userRepository;
    private final AthleteRepository athleteRepository;

    public AuthController(UserRepository userRepository, AthleteRepository athleteRepository) {
        this.userRepository = userRepository;
        this.athleteRepository = athleteRepository;
    }

    @GetMapping("/user")
    public Map<String, Object> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Map<String, Object> response = new HashMap<>();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            response.put("authenticated", false);
            return response;
        }

        response.put("authenticated", true);
        response.put("username", auth.getName());
        response.put("role", auth.getAuthorities().iterator().next().getAuthority());

        userRepository.findByUsername(auth.getName()).ifPresent(user -> {
            response.put("userId", user.getId());
            athleteRepository.findByUser(user).ifPresent(athlete -> {
                response.put("athleteId", athlete.getId());
                response.put("athleteName", athlete.getName());
                response.put("gender", athlete.getGender().name());
                response.put("country", athlete.getCountry());
            });
        });

        return response;
    }
}
