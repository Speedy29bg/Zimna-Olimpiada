package bg.nbu.olympics.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "biathlon_results", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"competition_id", "athlete_id"})
})
public class BiathlonResult {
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

    private Double skiTime; // basic cross-country ski time in seconds
    private Integer misses; // number of missed shots (each is +60s penalty)
    private Double penaltyTime; // misses * 60.0
    private Double finalTime; // skiTime + penaltyTime
    private String status = "PENDING"; // PENDING, FINISHED, DNF, DNS
    private Integer finalRank; // 1, 2, 3...

    @Column(nullable = false)
    private String medal = "NONE"; // NONE, GOLD, SILVER, BRONZE

    @Column(nullable = false)
    private boolean approved = true;

    public BiathlonResult() {}

    public BiathlonResult(Competition competition, Athlete athlete) {
        this.competition = competition;
        this.athlete = athlete;
        this.status = "PENDING";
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

    public Double getPenaltyTime() {
        return penaltyTime;
    }

    public void setPenaltyTime(Double penaltyTime) {
        this.penaltyTime = penaltyTime;
    }

    public Double getFinalTime() {
        return finalTime;
    }

    public void setFinalTime(Double finalTime) {
        this.finalTime = finalTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
