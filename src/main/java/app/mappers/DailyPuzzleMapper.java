package app.mappers;

import app.dtos.puzzles.DailyPuzzleResponseDTO;
import app.dtos.lichess.LichessDailyPuzzleDTO;
import app.dtos.puzzles.PuzzleAttemptResponseDTO;
import app.dtos.puzzles.PuzzleMoveResponseDTO;
import app.entities.DailyPuzzle;
import app.entities.DailyPuzzleAttempt;

import java.time.LocalDate;
import java.util.List;

public class DailyPuzzleMapper {

    public static DailyPuzzle toEntity(LichessDailyPuzzleDTO dto, LocalDate date){
        return new DailyPuzzle(date, dto.puzzle().id(), dto.puzzle().rating(), dto.puzzle().solution(), dto.puzzle().fen(), dto.puzzle().lastMove());
    }

    public static PuzzleAttemptResponseDTO toAttemptDto(DailyPuzzleAttempt attempt, List<String> solution) {
        int moveIndex = attempt.getMoveIndex();
        return new PuzzleAttemptResponseDTO(
                attempt.getDailyPuzzle().getId(),
                attempt.getStatus().name(),
                attempt.getAttemptsLeft(),
                attempt.getStartedAt(),
                attempt.getFinishedAt(),
                solution.subList(0, moveIndex),
                (solution.size() - moveIndex + 1) / 2);
    }
}
