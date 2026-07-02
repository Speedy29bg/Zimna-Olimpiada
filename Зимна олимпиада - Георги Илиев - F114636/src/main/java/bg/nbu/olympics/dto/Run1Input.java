package bg.nbu.olympics.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class Run1Input {
    @NotNull
    private Long athleteId;
    
    @PositiveOrZero
    private Double run1Time;
    
    @NotNull
    private String run1Status; // FINISHED, DNF, DNS

    public Run1Input() {}

    public Run1Input(Long athleteId, Double run1Time, String run1Status) {
        this.athleteId = athleteId;
        this.run1Time = run1Time;
        this.run1Status = run1Status;
    }

    public Long getAthleteId() {
        return athleteId;
    }

    public void setAthleteId(Long athleteId) {
        this.athleteId = athleteId;
    }

    public Double getRun1Time() {
        return run1Time;
    }

    public void setRun1Time(Double run1Time) {
        this.run1Time = run1Time;
    }

    public String getRun1Status() {
        return run1Status;
    }

    public void setRun1Status(String run1Status) {
        this.run1Status = run1Status;
    }
}
