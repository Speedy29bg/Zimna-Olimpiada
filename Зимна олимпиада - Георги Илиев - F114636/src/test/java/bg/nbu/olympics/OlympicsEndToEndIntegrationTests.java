package bg.nbu.olympics;

import bg.nbu.olympics.dto.*;
import bg.nbu.olympics.model.*;
import bg.nbu.olympics.repository.*;
import bg.nbu.olympics.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class OlympicsEndToEndIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AthleteRepository athleteRepository;

    @Autowired
    private CompetitionRepository competitionRepository;

    @Autowired
    private SlalomResultRepository slalomResultRepository;

    @Autowired
    private BiathlonResultRepository biathlonResultRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @BeforeEach
    public void cleanDb() {
        slalomResultRepository.deleteAll();
        biathlonResultRepository.deleteAll();
        competitionRepository.deleteAll();
        athleteRepository.deleteAll();
        userRepository.deleteAll();

        // Seed admin directly with ROLE_ADMIN
        userService.registerUser("admin", "admin123", "ROLE_ADMIN");
    }

    @Test
    public void testFullEndToEndRestFlow() throws Exception {
        // 1. Verify Public statistics are empty initially
        mockMvc.perform(get("/api/public/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageAge").value(0.0))
                .andExpect(jsonPath("$.totalAthletes").value(0))
                .andExpect(jsonPath("$.totalCompetitions").value(0));

        // 2. Perform Admin Login
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin")
                .param("password", "admin123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession();
        assertNotNull(session);

        // Verify login endpoint fails with bad credentials (worst case)
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin")
                .param("password", "wrongpass"))
                .andExpect(status().isUnauthorized());

        // 3. Create a Slalom Competition (Admin session)
        String compJson = objectMapper.writeValueAsString(
                new Competition("Winter Slalom 2026", CompetitionType.SLALOM, Gender.MALE, 18, LocalDate.of(2026, 2, 10))
        );
        
        MvcResult compResult = mockMvc.perform(post("/api/competitions")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(compJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.name").value("Winter Slalom 2026"))
                .andReturn();

        Competition createdComp = objectMapper.readValue(compResult.getResponse().getContentAsString(), Competition.class);
        assertNotNull(createdComp.getId());

        // 4. Create an Athlete (Admin session)
        String athleteJson = objectMapper.writeValueAsString(
                new Athlete("Marc Odermatt", "Switzerland", Gender.MALE, LocalDate.of(1997, 10, 2), null)
        );

        MvcResult athleteResult = mockMvc.perform(post("/api/athletes")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(athleteJson)
                .param("username", "skier")
                .param("password", "skier123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Marc Odermatt"))
                .andReturn();

        Athlete createdAthlete = objectMapper.readValue(athleteResult.getResponse().getContentAsString(), Athlete.class);
        assertNotNull(createdAthlete.getId());

        // 5. Login as Athlete and register for the competition
        MvcResult athleteLoginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "skier")
                .param("password", "skier123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ATHLETE"))
                .andReturn();

        MockHttpSession athleteSession = (MockHttpSession) athleteLoginResult.getRequest().getSession();
        assertNotNull(athleteSession);

        // Perform registration (best case)
        Map<String, Long> regPayload = new HashMap<>();
        regPayload.put("athleteId", createdAthlete.getId());
        regPayload.put("competitionId", createdComp.getId());

        mockMvc.perform(post("/api/registrations")
                .session(athleteSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(regPayload)))
                .andExpect(status().isOk());

        // Verify unauthorized registration (worst case: skier trying to register another athlete ID)
        Map<String, Long> badRegPayload = new HashMap<>();
        badRegPayload.put("athleteId", 999L);
        badRegPayload.put("competitionId", createdComp.getId());

        mockMvc.perform(post("/api/registrations")
                .session(athleteSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(badRegPayload)))
                .andExpect(status().isForbidden());

        // Admin approves the registration
        mockMvc.perform(put("/api/competitions/" + createdComp.getId() + "/registrations/" + createdAthlete.getId() + "/approve")
                .session(session))
                .andExpect(status().isOk());

        // 6. Input Run 1 Times (Admin session)
        List<Run1Input> run1Inputs = Arrays.asList(
                new Run1Input(createdAthlete.getId(), 48.550, "FINISHED")
        );

        mockMvc.perform(post("/api/results/slalom/" + createdComp.getId() + "/run1")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(run1Inputs)))
                .andExpect(status().isOk());

        // Verify start list for Run 2
        mockMvc.perform(get("/api/results/slalom/" + createdComp.getId() + "/run2-startlist")
                .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].athlete.name").value("Marc Odermatt"))
                .andExpect(jsonPath("$[0].run2Qualified").value(true));

        // 7. Input Run 2 Times (Admin session)
        List<Run2Input> run2Inputs = Arrays.asList(
                new Run2Input(createdAthlete.getId(), 50.110, "FINISHED")
        );

        mockMvc.perform(post("/api/results/slalom/" + createdComp.getId() + "/run2")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(run2Inputs)))
                .andExpect(status().isOk());

        // 8. Verify public standings and rankings (Gold medalist!)
        mockMvc.perform(get("/api/public/competitions/" + createdComp.getId() + "/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].athlete.name").value("Marc Odermatt"))
                .andExpect(jsonPath("$.results[0].totalTime").value(98.660))
                .andExpect(jsonPath("$.results[0].finalRank").value(1))
                .andExpect(jsonPath("$.results[0].medal").value("GOLD"));

        // Verify country standings
        mockMvc.perform(get("/api/public/standings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].country").value("Switzerland"))
                .andExpect(jsonPath("$[0].gold").value(1));

        // Verify stats
        mockMvc.perform(get("/api/public/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAthletes").value(1)) // only skier (admin has no athlete profile)
                .andExpect(jsonPath("$.totalCompetitions").value(1))
                .andExpect(jsonPath("$.youngestMedalist.name").value("Marc Odermatt"));
    }
}
