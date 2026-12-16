package app.dtos.puzzles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PuzzleAttemptResponseDTO(LocalDate puzzleDate, String status, int attemptsLeft, LocalDateTime startedAt, LocalDateTime finishedAt, List<String> playedMoves, int movesLeft) {
}
