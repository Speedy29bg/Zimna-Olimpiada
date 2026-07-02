package bg.nbu.olympics.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class BiathlonInput {
    @NotNull
    private Long athleteId;

    @PositiveOrZero
    private Double skiTime;

    @Min(0)
    private Integer misses;

    @NotNull
    private String status; // FINISHED, DNF, DNS

    public BiathlonInput() {}

    public BiathlonInput(Long athleteId, Double skiTime, Integer misses, String status) {
        this.athleteId = athleteId;
        this.skiTime = skiTime;
        this.misses = misses;
        this.status = status;
    }

    public Long getAthleteId() {
        return athleteId;
    }

    public void setAthleteId(Long athleteId) {
        this.athleteId = athleteId;
    }

    public Double getSkiTime() {
        return skiTime;
    }

    public void setSkiTime(Double skiTime) {
        this.skiTime = skiTime;
    }

    public Integer getMisses() {
        return misses;
    }

    public void setMisses(Integer misses) {
        this.misses = misses;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
