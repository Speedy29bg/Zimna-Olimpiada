package bg.nbu.olympics.controller;

import bg.nbu.olympics.dto.*;
import bg.nbu.olympics.model.*;
import bg.nbu.olympics.service.CompetitionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CompetitionController {
    private final CompetitionService competitionService;

    public CompetitionController(CompetitionService competitionService) {
        this.competitionService = competitionService;
    }

    // ADMIN: Get all competitions
    @GetMapping("/competitions")
    public List<Competition> getAllCompetitions() {
        return competitionService.getAllCompetitions();
    }

    // ADMIN: Get competition by ID
    @GetMapping("/competitions/{id}")
    public Competition getCompetitionById(@PathVariable Long id) {
        return competitionService.getCompetitionById(id);
    }

    // ADMIN: Create competition
    @PostMapping("/competitions")
    public Competition createCompetition(@Valid @RequestBody Competition competition) {
        return competitionService.createCompetition(competition);
    }

    // ADMIN: Update competition
    @PutMapping("/competitions/{id}")
    public Competition updateCompetition(@PathVariable Long id, @Valid @RequestBody Competition competition) {
        return competitionService.updateCompetition(id, competition);
    }

    // ADMIN: Delete competition
    @DeleteMapping("/competitions/{id}")
    public ResponseEntity<Void> deleteCompetition(@PathVariable Long id) {
        competitionService.deleteCompetition(id);
        return ResponseEntity.ok().build();
    }

    // ADMIN: Reset competition results and status back to CREATED
    @PostMapping("/competitions/{id}/reset")
    public ResponseEntity<Void> resetCompetition(@PathVariable Long id) {
        competitionService.resetCompetition(id);
        return ResponseEntity.ok().build();
    }

    // ADMIN: Input Slalom Run 1 Times
    @PostMapping("/results/slalom/{id}/run1")
    public List<SlalomResult> inputRun1Times(@PathVariable Long id, @RequestBody List<Run1Input> inputs) {
        return competitionService.inputRun1Times(id, inputs);
    }

    // ADMIN: Get Slalom Run 2 start order (slowest first)
    @GetMapping("/results/slalom/{id}/run2-startlist")
    public List<SlalomResult> getRun2StartList(@PathVariable Long id) {
        return competitionService.getRun2StartList(id);
    }

    // ADMIN: Input Slalom Run 2 Times
    @PostMapping("/results/slalom/{id}/run2")
    public List<SlalomResult> inputRun2Times(@PathVariable Long id, @RequestBody List<Run2Input> inputs) {
        return competitionService.inputRun2Times(id, inputs);
    }

    // ADMIN: Input Biathlon Results
    @PostMapping("/results/biathlon/{id}")
    public List<BiathlonResult> inputBiathlonResults(@PathVariable Long id, @RequestBody List<BiathlonInput> inputs) {
        return competitionService.inputBiathlonResults(id, inputs);
    }
}
