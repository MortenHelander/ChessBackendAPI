package app.mappers;

import app.dtos.games.GameResponseDTO;
import app.dtos.games.MoveResponseDTO;
import app.dtos.games.PlayerResponseDTO;
import app.entities.Game;
import app.entities.Move;
import app.entities.Player;
import app.gameengine.Board;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GameMapper {

    public static GameResponseDTO toDTO(Game game){

        List<PlayerResponseDTO> players = PlayerMapper.entityToDtoAsList(game.getPlayers());

        return new GameResponseDTO(game.getId(), game.getStartedAt(), game.getGameMode().name(), game.getGameStatus().name(), game.getWinnerColor(),
                game.getEndReason(), game.isWhitesTurn(), players, null, null, null);
    }

    public static GameResponseDTO toDTO(Game game, Board board, Map<String, List<String>> legalMoves){
        List<PlayerResponseDTO> players = PlayerMapper.entityToDtoAsList(game.getPlayers());
        MoveResponseDTO lastMove = game.getMoves().isEmpty() ? null : MoveMapper.toDto(game.getMoves().getLast());
        return new GameResponseDTO(game.getId(), game.getStartedAt(), game.getGameMode().name(), game.getGameStatus().name(), game.getWinnerColor(),
                game.getEndReason(), game.isWhitesTurn(), players, BoardMapper.toPieceMap(board), lastMove, legalMoves);
    }


    public static List<GameResponseDTO> toDTOFromList(List<Game> games){
        List<GameResponseDTO> dtos = new ArrayList<>();
        for (Game game : games) {
            dtos.add(toDTO(game));
        }
        return dtos;
    }
}
