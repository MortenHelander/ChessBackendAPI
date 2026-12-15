package app.controllers;

import app.dtos.games.*;
import app.dtos.users.UserVerifiedPasswordDTO;
import app.entities.enums.GameMode;
import app.security.AccessRoleName;
import app.services.GameService;
import app.websocket.GameConnectionRegistry;
import io.javalin.apibuilder.EndpointGroup;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;

import static io.javalin.apibuilder.ApiBuilder.*;
import static io.javalin.apibuilder.ApiBuilder.delete;

@Slf4j
public class GameController implements EndpointGroup {
    private final GameService gameService;
    private final GameConnectionRegistry gameRegistry;

    public GameController(GameService gameService, GameConnectionRegistry gameRegistry){
        this.gameService = gameService;
        this.gameRegistry = gameRegistry;
    }


    @Override
    public void addEndpoints() {

        post("/api/v1/games", this::createGame, AccessRoleName.USER);
        get("/api/v1/games", this::getAllGames, AccessRoleName.USER);
        get("/api/v1/games/{id}", this::getGame, AccessRoleName.USER);
        delete("/api/v1/games/{id}", this::deleteGame, AccessRoleName.ADMIN);

        get("/api/v1/games/{id}/moves", this::getMoves, AccessRoleName.USER);
        post("/api/v1/games/{id}/moves", this::moveAndShiftTurn, AccessRoleName.USER);
        post("/api/v1/games/{id}/resign", this::resign, AccessRoleName.USER);
    }

    public void createGame(Context ctx){
        GameCreateDTO createDto = ctx.bodyValidator(GameCreateDTO.class)
                .check(dto -> dto.whiteUserId() != null, "No player 1 connected")
                .check(dto -> dto.blackUserId() != null, "No player 2 connected")
                .check(dto -> !Objects.equals(dto.whiteUserId(), dto.blackUserId()), "Player 1 and player 2 cannot be the same")
                .check(dto -> dto.gameMode().matches(GameMode.CLASSIC.name()) || dto.gameMode().matches(GameMode.FUN.name())
                        || dto.gameMode().matches(GameMode.TRAINING.name()), "No valid game mode chosen")
                .get();

        GameResponseDTO response = gameService.createGame(createDto);
        ctx.status(HttpStatus.CREATED);
        ctx.json(response);
    }

    public void getAllGames(Context ctx){
        List<GameResponseDTO> games = gameService.getAllGames();
        ctx.status(HttpStatus.OK);
        ctx.json(games);
    }

    public void getGame(Context ctx){
        Integer id = ctx.pathParamAsClass("id", Integer.class)
                .check(value -> value > 0, "ID must be positive").get();
        GameResponseDTO gameResponseDTO = gameService.getGame(id);
        ctx.status(HttpStatus.OK); //200
        ctx.json(gameResponseDTO);
    }

    public void deleteGame(Context ctx){
        Integer id = ctx.pathParamAsClass("id", Integer.class)
                .check(value -> value > 0, "ID must be positive").get();

        gameService.deleteGame(id);
        ctx.status(HttpStatus.NO_CONTENT); //204
    }

    public void getMoves(Context ctx){
        Integer id = ctx.pathParamAsClass("id", Integer.class)
                .check(value -> value > 0, "ID must be positive").get();

        List<MoveResponseDTO> moves = gameService.getMoves(id);
        ctx.status(HttpStatus.OK);
        ctx.json(moves);
    }

    public void moveAndShiftTurn(Context ctx){
        Integer gameId = ctx.pathParamAsClass("id", Integer.class)
                .check(value -> value > 0, "ID must be positive").get();

        MoveRequestDTO move = ctx.bodyValidator(MoveRequestDTO.class)
                .check(dto -> dto.from() != null && !dto.from().isBlank(), "From position is required")
                .check(dto -> dto.to() != null && !dto.to().isBlank(), "To position is required")
                .get();

        UserVerifiedPasswordDTO user = ctx.attribute("user");

        GameResponseDTO response = gameService.moveAndShiftTurn(gameId, move, user.id());
        gameRegistry.broadcast(gameId, new GameEventDTO("GAME_UPDATED", response));
        ctx.status(HttpStatus.CREATED);
        ctx.json(response);
    }

    public void resign(Context ctx){
        Integer gameId = ctx.pathParamAsClass("id", Integer.class)
                .check(value -> value > 0, "ID must be positive").get();

        UserVerifiedPasswordDTO user = ctx.attribute("user");

        GameResponseDTO response = gameService.resign(gameId, user.id());
        gameRegistry.broadcast(gameId, new GameEventDTO("GAME_UPDATED", response));
        ctx.status(HttpStatus.OK);
        ctx.json(response);
    }
}
