package app.dtos.puzzles;

import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.Map;

public record DailyPuzzleResponseDTO(LocalDate date, String fen, int rating, String lastMove, boolean isWhitesTurn, int movesToSolve,
                                     @Nullable PuzzleAttemptResponseDTO attempt, Map<String, String> board, @Nullable String lastPlayedMove) {
}
