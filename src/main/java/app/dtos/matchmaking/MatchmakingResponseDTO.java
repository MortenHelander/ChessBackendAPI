package app.dtos.matchmaking;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.jetbrains.annotations.Nullable;

public record MatchmakingResponseDTO(String status, @Nullable Integer gameId) {

    public static final String MATCHED = "MATCHED";
    public static final String WAITING = "WAITING";
    public static final String NONE = "NONE";

    public static MatchmakingResponseDTO matched(Integer gameId) {
        return new MatchmakingResponseDTO(MATCHED, gameId);
    }

    public static MatchmakingResponseDTO waiting() {
        return new MatchmakingResponseDTO(WAITING, null);
    }

    public static MatchmakingResponseDTO none() {
        return new MatchmakingResponseDTO(NONE, null);
    }

    @JsonIgnore // helper for Java code only, not sent as a JSON field
    public boolean isMatched() {
        return MATCHED.equals(status);
    }
}
