package app.mappers;

import app.gameengine.Board;
import java.util.HashMap;
import java.util.Map;

public class BoardMapper {

    public static Map<String, String> toPieceMap(Board board){
        Map<String, String> result = new HashMap<>();
        board.getAllPieces().forEach((position, piece )-> {
            String square = position.name().toLowerCase();
            String code = (piece.isWhite() ? "W" : "B") + letterFor(piece.getType());
            result.put(square, code);
        });
        return result;
    }

    private static String letterFor(String type){
        return switch (type) {
            case "knight" -> "N";
            default -> type.substring(0, 1).toUpperCase();
        };
    }
}
