package app.services;

import app.dtos.games.GameCreateDTO;
import app.dtos.games.GameResponseDTO;
import app.dtos.matchmaking.MatchmakingResponseDTO;
import app.entities.enums.GameMode;
import lombok.extern.slf4j.Slf4j;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * In-memory matchmaking queue.
 *
 * One player can wait per game mode. When a second player joins the same mode,
 * a game is created and both are matched.
 *
 * Thread safety: every public method is synchronized, so only one request at a time
 * can read or change the queue. That makes "is someone waiting? -> take them out"
 * one atomic step, and two simultaneous joins can never both end up waiting,
 * or both get matched with the same player.
 *
 * Limitations: the queue lives in memory, so it is emptied on restart and only works
 * with a single server instance.
 */
@Slf4j
public class MatchmakingService {

    // A waiting player who hasn't polled for this long is treated as gone (closed tab etc.)
    private static final long WAIT_TIMEOUT_MS = 15_000;

    private final GameService gameService;

    // userId waiting per game mode (at most one per mode)
    private final Map<GameMode, Integer> waiting = new EnumMap<>(GameMode.class);

    // userId -> gameId, for waiting players to pick up their match on the next poll
    private final Map<Integer, Integer> matched = new HashMap<>();

    // userId -> last time we heard from them (join or status poll), in milliseconds
    private final Map<Integer, Long> lastSeen = new HashMap<>();

    public MatchmakingService(GameService gameService) {
        this.gameService = gameService;
    }

    public synchronized MatchmakingResponseDTO join(Integer userId, GameMode mode) {
        // Already matched (e.g. a double click after the match was made): just return it again
        Integer existingGame = matched.get(userId);
        if (existingGame != null) {
            return MatchmakingResponseDTO.matched(existingGame);
        }

        // A player can only wait in one mode at a time
        removeFromAllModes(userId);
        lastSeen.put(userId, now());

        Integer opponentId = waiting.get(mode);

        // Nobody (still active) is waiting: this player becomes the one waiting
        if (opponentId == null || isStale(opponentId)) {
            if (opponentId != null) {
                log.info("Removing stale player {} from {} queue", opponentId, mode);
                forget(opponentId);
            }
            waiting.put(mode, userId);
            return MatchmakingResponseDTO.waiting();
        }

        // Someone is waiting: take them out of the queue and create the game
        waiting.remove(mode);

        boolean opponentIsWhite = ThreadLocalRandom.current().nextBoolean();
        Integer whiteId = opponentIsWhite ? opponentId : userId;
        Integer blackId = opponentIsWhite ? userId : opponentId;

        GameResponseDTO game;
        try {
            game = gameService.createGame(new GameCreateDTO(whiteId, blackId, mode.name()));
        } catch (RuntimeException e) {
            // Game creation failed: put the opponent back so they don't lose their place
            waiting.put(mode, opponentId);
            throw e;
        }

        // The waiting player picks this up on their next status poll
        matched.put(opponentId, game.id());
        lastSeen.remove(userId);
        log.info("Matched users {} and {} in game {} ({})", whiteId, blackId, game.id(), mode);

        return MatchmakingResponseDTO.matched(game.id());
    }

    public synchronized MatchmakingResponseDTO status(Integer userId) {
        // remove = delivered once; after this the frontend navigates to the game
        Integer gameId = matched.remove(userId);
        if (gameId != null) {
            lastSeen.remove(userId);
            return MatchmakingResponseDTO.matched(gameId);
        }

        if (waiting.containsValue(userId)) {
            lastSeen.put(userId, now()); // still here: keep the place in the queue
            return MatchmakingResponseDTO.waiting();
        }

        return MatchmakingResponseDTO.none();
    }

    public synchronized void leave(Integer userId) {
        forget(userId);
    }

    // ---------- helpers (only called from inside synchronized methods) ----------

    private void removeFromAllModes(Integer userId) {
        waiting.values().removeIf(id -> id.equals(userId));
    }

    private void forget(Integer userId) {
        removeFromAllModes(userId);
        lastSeen.remove(userId);
    }

    private boolean isStale(Integer userId) {
        Long seen = lastSeen.get(userId);
        return seen == null || now() - seen > WAIT_TIMEOUT_MS;
    }

    private long now() {
        return System.currentTimeMillis();
    }
}
