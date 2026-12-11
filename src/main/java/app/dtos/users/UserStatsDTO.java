package app.dtos.users;

public record UserStatsDTO(Integer id, String username, Integer gamesPlayed, Integer wins, Integer losses, Integer draws, double mmr) {
}
