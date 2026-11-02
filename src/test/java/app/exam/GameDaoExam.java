package app.exam;

import app.config.HibernateTestConfig;
import app.daos.GameDAO;
import app.entities.Game;
import app.entities.Move;
import app.entities.enums.Color;
import app.entities.enums.EndReason;
import app.entities.enums.GameStatus;
import app.gameengine.Position;
import app.testutils.GameTestPopulator;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.*;
import java.util.Map;

public class GameDaoExam {
    private final EntityManagerFactory emf = HibernateTestConfig.getEntityManagerFactory();

    private GameDAO gameDAO;
    private Map<String, Game> seeded;

    @BeforeEach
    void beforeEach(){
        seeded = GameTestPopulator.populate(emf);
        gameDAO = new GameDAO(emf);
    }

    @Test
    void twoConcurrentRequest_gameDaoUpdate_throwsOptimisticLockEx(){
        Game seed = seeded.get("game1");
        Integer id = seed.getId();

        //two detached version of entity
        Game game1 = gameDAO.getByIdWithMoves(id);
        Game game2 = gameDAO.getByIdWithMoves(id);

        assertThat(game1.getMoves().size(), is(4));

        Move move = new Move(Position.D7, Position.D5);

        game1.addMoveAndShiftTurn(move);
        game2.finishGame(GameStatus.CHECKMATE, Color.WHITE, EndReason.CHECKMATE);

        Game updated1 = gameDAO.update(game1);

        Exception ex = assertThrows(Exception.class, () -> gameDAO.update(game2));

        assertThat(ex, instanceOf(OptimisticLockException.class));
        assertThat(updated1.getMoves().size(), is(5));
    }
}
