package bg.nbu.olympics.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "slalom_results", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"competition_id", "athlete_id"})
})
public class SlalomResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "competition_id")
    private Competition competition;

    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "athlete_id")
    private Athlete athlete;

    private Double run1Time; 
    private String run1Status = "PENDING"; 

    private Double run2Time; // in seconds
    private String run2Status = "PENDING"; 

    private Boolean run2Qualified = false;
    private Double totalTime; // run1Time + run2Time (if both FINISHED)
    private Integer finalRank; // 1, 2, 3, etc.

    @Column(nullable = false)
    private String medal = "NONE"; // NONE, GOLD, SILVER, BRONZE

    @Column(nullable = false)
    private boolean approved = true;

    public SlalomResult() {}

    public SlalomResult(Competition competition, Athlete athlete) {
        this.competition = competition;
        this.athlete = athlete;
        this.run1Status = "PENDING";
        this.run2Status = "PENDING";
        this.run2Qualified = false;
        this.medal = "NONE";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Competition getCompetition() {
        return competition;
    }

    public void setCompetition(Competition competition) {
        this.competition = competition;
    }

    public Athlete getAthlete() {
        return athlete;
    }

    public void setAthlete(Athlete athlete) {
        this.athlete = athlete;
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

    public Boolean getRun2Qualified() {
        return run2Qualified;
    }

    public void setRun2Qualified(Boolean run2Qualified) {
        this.run2Qualified = run2Qualified;
    }

    public Double getTotalTime() {
        return totalTime;
    }

    public void setTotalTime(Double totalTime) {
        this.totalTime = totalTime;
    }

    public Integer getFinalRank() {
        return finalRank;
    }

    public void setFinalRank(Integer finalRank) {
        this.finalRank = finalRank;
    }

    public String getMedal() {
        return medal;
    }

    public void setMedal(String medal) {
        this.medal = medal;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }
}
