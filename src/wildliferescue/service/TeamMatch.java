package wildliferescue.service;

import wildliferescue.model.RescueTeam;

public class TeamMatch implements Comparable<TeamMatch> {
    private final RescueTeam team;
    private final int score;

    public TeamMatch(RescueTeam team, int score) {
        this.team = team;
        this.score = score;
    }

    public RescueTeam getTeam() {
        return team;
    }

    public int getScore() {
        return score;
    }

    // Sorts by highest score first, then by team ID.
    @Override
    public int compareTo(TeamMatch o) {
        int c = Integer.compare(o.score, score);
        return c != 0 ? c : team.getId().compareTo(o.team.getId());
    }

    @Override
    public String toString() {
        return "Team: " + team;
    }
}