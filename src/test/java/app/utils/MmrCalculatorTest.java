package app.utils;

import app.entities.enums.Result;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

public class MmrCalculatorTest {

    @Test
    void expectedScore_equalRatings_isHalf() {
        assertThat(MmrCalculator.expectedScore(500, 500), is(0.5));
    }

    @Test
    void expectedScore_400PointsStronger_isAbout91Percent() {
        assertThat(MmrCalculator.expectedScore(900, 500), closeTo(0.909, 0.001));
    }

    @Test
    void expectedScore_bothSidesAddUpToOne() {
        double sum = MmrCalculator.expectedScore(500, 600) + MmrCalculator.expectedScore(600, 500);
        assertThat(sum, closeTo(1.0, 0.0001));
    }

    @Test
    void newRating_underdogWins_gainsMoreThanHalfOfK() {
        // 500 beats 600: expected 0.36, so 500 + 32 * 0.64 = 520
        assertThat(MmrCalculator.newRating(500, 600, Result.WIN), is(520.0));
        assertThat(MmrCalculator.newRating(600, 500, Result.LOSS), is(580.0));
    }

    @Test
    void newRating_favouriteWins_gainsLess() {
        // 1000 beats 900: expected 0.64, so 1000 + 32 * 0.36 = 1012
        assertThat(MmrCalculator.newRating(1000, 900, Result.WIN), is(1012.0));
        assertThat(MmrCalculator.newRating(900, 1000, Result.LOSS), is(888.0));
    }

    @Test
    void newRating_drawBetweenEquals_changesNothing() {
        assertThat(MmrCalculator.newRating(500, 500, Result.DRAW), is(500.0));
    }

    @Test
    void newRating_drawAgainstStrongerPlayer_gainsALittle() {
        assertThat(MmrCalculator.newRating(500, 600, Result.DRAW), is(504.0));
    }

    @Test
    void scoreFor_winDrawLoss() {
        assertThat(MmrCalculator.scoreFor(Result.WIN), is(1.0));
        assertThat(MmrCalculator.scoreFor(Result.DRAW), is(0.5));
        assertThat(MmrCalculator.scoreFor(Result.LOSS), is(0.0));
    }
}
