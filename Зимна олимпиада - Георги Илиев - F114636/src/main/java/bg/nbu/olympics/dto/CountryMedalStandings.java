package bg.nbu.olympics.dto;

public class CountryMedalStandings {
    private String country;
    private long gold = 0;
    private long silver = 0;
    private long bronze = 0;
    private long total = 0;

    public CountryMedalStandings() {}

    public CountryMedalStandings(String country, long gold, long silver, long bronze) {
        this.country = country;
        this.gold = gold;
        this.silver = silver;
        this.bronze = bronze;
        this.total = gold + silver + bronze;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public long getGold() {
        return gold;
    }

    public void setGold(long gold) {
        this.gold = gold;
        this.total = this.gold + this.silver + this.bronze;
    }

    public long getSilver() {
        return silver;
    }

    public void setSilver(long silver) {
        this.silver = silver;
        this.total = this.gold + this.silver + this.bronze;
    }

    public long getBronze() {
        return bronze;
    }

    public void setBronze(long bronze) {
        this.bronze = bronze;
        this.total = this.gold + this.silver + this.bronze;
    }

    public long getTotal() {
        return total;
    }
}
