package app.services;

import app.daos.*;
import app.dtos.games.GameCreateDTO;
import app.dtos.games.GameResponseDTO;
import app.dtos.games.MoveRequestDTO;
import app.dtos.games.MoveResponseDTO;
import app.entities.*;
import app.entities.enums.*;
import app.exceptions.ApiException;
import app.gameengine.*;
import app.gameengine.game_logic.*;
import app.gameengine.gameservices.PieceFinder;
import app.gameengine.gameservices.PositionConverter;
import app.gameengine.pieces.Piece;
import app.mappers.GameMapper;
import app.mappers.MoveMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameService {
    private final UserService userService;
    private final PlayerDAO playerDAO;
    private final GameDAO gameDAO;
    private final MoveDAO moveDAO;
    private final UserDAO userDAO;
    private final UserStatsDAO userStatsDao;

    public GameService(UserService userService, PlayerDAO playerDAO, GameDAO gameDAO, MoveDAO moveDAO, UserDAO userDAO, UserStatsDAO userStatsDao) {
        this.userService = userService;
        this.playerDAO = playerDAO;
        this.gameDAO = gameDAO;
        this.moveDAO = moveDAO;
        this.userDAO = userDAO;
        this.userStatsDao = userStatsDao;
    }

    public GameResponseDTO createGame(GameCreateDTO gameCreateDTO) {
        User whiteUser = userDAO.getById(gameCreateDTO.whiteUserId());
        User blackUser = userDAO.getById(gameCreateDTO.blackUserId());

        Player whitePlayer = new Player(Color.WHITE, false);
        Player blackPlayer = new Player(Color.BLACK, false);
        whitePlayer.setUser(whiteUser);
        blackPlayer.setUser(blackUser);

        Game game = Game.newGame(GameMode.valueOf(gameCreateDTO.gameMode()), whitePlayer, blackPlayer);
        Board board = new Board();
        board.initializeNewBoard();
        Game saved = gameDAO.create(game);
        return GameMapper.toDTO(saved, board, null);
    }

    public List<GameResponseDTO> getAllGames() {
        return GameMapper.toDTOFromList(gameDAO.getAll());
    }

    public GameResponseDTO getGame(Integer id) {
        Game game = gameDAO.getByIdWithMoves(id);
        Board board = ReplayHelper.rebuildBoard(game.getMoves());
        Map<String, List<String>> legalMoves = new HashMap<>();
        if (game.getGameStatus() == GameStatus.IN_PROGRESS){
            Map<Position, Piece> pieces = game.isWhitesTurn() ? board.getAllWhitePieces() : board.getAllBlackPieces();
            pieces.forEach((position, piece) -> {
                List<Position> targets = MoveValidator.getLegalMoves(board, piece, position);
                if (!targets.isEmpty()){
                    legalMoves.put(position.name().toLowerCase(), targets.stream().map(n -> n.name().toLowerCase()).toList());
                }
            });
        }
        return GameMapper.toDTO(game, board, legalMoves);
    }

    public void deleteGame(Integer id) {
        gameDAO.delete(id);
    }

    public List<MoveResponseDTO> getMoves(Integer id) {
        Game game = gameDAO.getById(id); //check existing game first for error check
        List<Move> moves = moveDAO.getAllMovesByGameId(game.getId());
        return MoveMapper.toDtosFromList(moves);
    }

    public GameResponseDTO moveAndShiftTurn(Integer gameId, MoveRequestDTO moveRequest, Integer userId) {
        Game game = gameDAO.getByIdWithMoves(gameId);
        if (game.getGameStatus() != GameStatus.IN_PROGRESS) {
            throw new ApiException(400, "Game is finished");
        }

        Player foundPlayer = game.getPlayers().stream()
                .filter(p -> p.getUser() != null && p.getUser().getId().equals(userId)).findFirst()
                .orElseThrow(() -> new ApiException(403, "You are not a player in this game"));

        boolean playerIsWhite = (foundPlayer.getColor() == Color.WHITE); //convert color enum to boolean
        if (playerIsWhite != game.isWhitesTurn()) {
            throw new ApiException(400, "Not your turn");
        }

        Board board = ReplayHelper.rebuildBoard(game.getMoves());
        Position from = PositionConverter.fromString(moveRequest.from());
        Position to = PositionConverter.fromString(moveRequest.to());
        Piece piece = PieceFinder.findPiece(board, from);

        if (piece == null) {
            throw new ApiException(400, "No piece on selected square");
        } else if (piece.isWhite() != game.isWhitesTurn()) {
            throw new ApiException(400, "You can't move your opponent's pieces");
        }
        if (!MoveValidator.getLegalMoves(board, piece, from).contains(to)) {
            throw new ApiException(400, "Illegal move");
        }
        MoveResult result = board.move(piece, from, to);
        if (!result.success()) {
            throw new ApiException(400, "Illegal move");
        }
        if (result.isAwaitingPromotion()) {
            if (moveRequest.promotionLetter() == null) {
                throw new ApiException(400, "Promotion piece required");
            } else {
                board.promotion(new Promotion(PromotionHelper.getPromotionPieceType(moveRequest.promotionLetter()), to));
            }
        }

        boolean isOpponentWhite = !game.isWhitesTurn();
        if (CheckChecker.isCheckMate(board, isOpponentWhite)) {
            game.finishGame(GameStatus.CHECKMATE, game.isWhitesTurn() ? Color.WHITE : Color.BLACK, EndReason.CHECKMATE);
        } else if (DrawChecker.isStaleMate(board, isOpponentWhite)) {
            game.finishGame(GameStatus.DRAW, null, EndReason.STALEMATE);
        } else if (DrawChecker.isInsufficientMaterial(board)) {
            game.finishGame(GameStatus.DRAW, null, EndReason.INSUFFICIENT_MATERIAL);
        }

        String letter = result.isAwaitingPromotion() ? moveRequest.promotionLetter() : null;
        boolean givesCheck = CheckChecker.isSideInCheck(board, isOpponentWhite);
        Move move = new Move(from, to, letter, givesCheck);
        game.addMoveAndShiftTurn(move);
        if (game.getGameStatus() == GameStatus.IN_PROGRESS && DrawChecker.isFiftyMoveRule(game.getMoves())) {
            game.finishGame(GameStatus.DRAW, null, EndReason.FIFTY_MOVE_RULE);
        }
        if (game.getGameStatus() == GameStatus.IN_PROGRESS && DrawChecker.isThreefoldRepetition(game.getMoves())) {
            game.finishGame(GameStatus.DRAW, null, EndReason.THREEFOLD_REPETITION);
        }
        Game persistedGame = gameDAO.update(game);
        if (persistedGame.getGameStatus() != GameStatus.IN_PROGRESS) {
            recordResult(persistedGame);
        }

        return getGame(gameId);
    }

    public GameResponseDTO resign(Integer gameId, Integer userId) {
        Game game = gameDAO.getById(gameId);
        if (game.getGameStatus() != GameStatus.IN_PROGRESS) {
            throw new ApiException(400, "Game is finished");
        }

        Player foundPlayer = game.getPlayers().stream()
                .filter(p -> p.getUser() != null && p.getUser().getId().equals(userId)).findFirst()
                .orElseThrow(() -> new ApiException(403, "You are not a player in this game"));

        game.resign(foundPlayer.getColor());
        Game updated = gameDAO.update(game);
        recordResult(updated);
        return getGame(gameId);
    }

    private void recordResult(Game game) {
        Player white = game.getPlayers().stream().filter(p -> p.getColor() == Color.WHITE).findFirst().orElseThrow();
        Player black = game.getPlayers().stream().filter(p -> p.getColor() == Color.BLACK).findFirst().orElseThrow();

        if (white.getUser() != null && black.getUser() != null) {
            userStatsDao.recordGameResult(white.getUser().getId(), black.getUser().getId(), resultFor(game, Color.WHITE));
            return;
        }
        // game against an AI: the human's win/loss/draw counts, but the rating doesn't change
        for (Player player : game.getPlayers()) {
            if (player.getUser() != null) {
                userStatsDao.recordResult(player.getUser().getId(), resultFor(game, player.getColor()));
            }
        }
    }

    private Result resultFor(Game game, Color color) {
        if (game.getWinnerColor() == Color.NO_COLOR) {
            return Result.DRAW;
        }
        return game.getWinnerColor() == color ? Result.WIN : Result.LOSS;
    }
}
