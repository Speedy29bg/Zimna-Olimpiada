package bg.nbu.olympics.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class Run2Input {
    @NotNull
    private Long athleteId;
    
    @PositiveOrZero
    private Double run2Time;
    
    @NotNull
    private String run2Status; // FINISHED, DNF, DNS

    public Run2Input() {}

    public Run2Input(Long athleteId, Double run2Time, String run2Status) {
        this.athleteId = athleteId;
        this.run2Time = run2Time;
        this.run2Status = run2Status;
    }

    public Long getAthleteId() {
        return athleteId;
    }

    public void setAthleteId(Long athleteId) {
        this.athleteId = athleteId;
    }

    public Double getRun2Time() {
        return run2Time;
    }

    public void setRun2Time(Double run2Time) {
        this.run2Time = run2Time;
    }

    public String getRun2Status() {
        return run2Status;
    }

    public void setRun2Status(String run2Status) {
        this.run2Status = run2Status;
    }
}
