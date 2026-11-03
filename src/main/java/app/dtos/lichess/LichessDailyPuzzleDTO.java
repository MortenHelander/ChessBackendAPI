package app.dtos.lichess;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LichessDailyPuzzleDTO(Puzzle puzzle) {
}
