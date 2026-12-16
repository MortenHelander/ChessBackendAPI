package app.dtos.puzzles;

import org.jetbrains.annotations.Nullable;

public record PuzzleStatsDTO(int totalPlayed, int solved, int failed,
                             @Nullable Double solveRate, @Nullable Double averageTries) {
}