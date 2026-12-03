package wildliferescue.service;

import wildliferescue.model.RescueTeam;

/** A suitable team together with its suitability score (higher = better). */
public class TeamMatch implements Comparable<TeamMatch> {
    private final RescueTeam team;
    private final int score;

    public TeamMatch(RescueTeam team, int score) {
        this.team = team;
        this.score = score;
    }

    public RescueTeam getTeam() { return team; }
    public int getScore() { return score; }

    @Override public int compareTo(TeamMatch o) {
        int c = Integer.compare(o.score, score);
        return c != 0 ? c : team.getId().compareTo(o.team.getId());
    }

    @Override public String toString() { return team.toString(); }
}
