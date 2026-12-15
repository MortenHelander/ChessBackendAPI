package app.dtos.games;

import app.entities.enums.Color;
import app.entities.enums.EndReason;
import org.jetbrains.annotations.Nullable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record GameResponseDTO(int id, LocalDateTime startedAt, String gameMode, String gameStatus, Color winnerColor,
                              EndReason endReason, boolean isWhitesTurn, List<PlayerResponseDTO> players,
                              @Nullable Map<String, String> board, @Nullable MoveResponseDTO lastMove, @Nullable Map<String, List<String>> legalMoves) {
}
