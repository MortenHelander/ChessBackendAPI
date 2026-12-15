package app.controllers;

import app.dtos.matchmaking.MatchmakingRequestDTO;
import app.dtos.matchmaking.MatchmakingResponseDTO;
import app.dtos.users.UserVerifiedPasswordDTO;
import app.entities.enums.GameMode;
import app.security.AccessRoleName;
import app.services.MatchmakingService;
import io.javalin.apibuilder.EndpointGroup;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;

import static io.javalin.apibuilder.ApiBuilder.*;

@Slf4j
public class MatchmakingController implements EndpointGroup {
    private final MatchmakingService matchmakingService;

    public MatchmakingController(MatchmakingService matchmakingService) {
        this.matchmakingService = matchmakingService;
    }

    @Override
    public void addEndpoints() {
        post("/api/v1/matchmaking", this::join, AccessRoleName.USER);
        get("/api/v1/matchmaking", this::status, AccessRoleName.USER);
        delete("/api/v1/matchmaking", this::leave, AccessRoleName.USER);
    }

    // POST: join the queue for a game mode.
    // 201 + gameId if someone was already waiting, 202 if you are now the one waiting.
    public void join(Context ctx) {
        MatchmakingRequestDTO request = ctx.bodyValidator(MatchmakingRequestDTO.class)
                .check(dto -> dto.gameMode() != null && isValidGameMode(dto.gameMode()), "No valid game mode chosen")
                .get();

        UserVerifiedPasswordDTO user = ctx.attribute("user");

        MatchmakingResponseDTO response = matchmakingService.join(user.id(), GameMode.valueOf(request.gameMode()));

        if (response.isMatched()) {
            ctx.status(HttpStatus.CREATED); //201: a game was created
        } else {
            ctx.status(HttpStatus.ACCEPTED); //202: request accepted, waiting for an opponent
        }
        ctx.json(response);
    }

    // GET: has the waiting player been matched yet? (the frontend polls this)
    public void status(Context ctx) {
        UserVerifiedPasswordDTO user = ctx.attribute("user");

        MatchmakingResponseDTO response = matchmakingService.status(user.id());
        ctx.status(HttpStatus.OK); //200
        ctx.json(response);
    }

    // DELETE: leave the queue (Cancel button)
    public void leave(Context ctx) {
        UserVerifiedPasswordDTO user = ctx.attribute("user");

        matchmakingService.leave(user.id());
        ctx.status(HttpStatus.NO_CONTENT); //204
    }

    private boolean isValidGameMode(String gameMode) {
        return Arrays.stream(GameMode.values())
                .anyMatch(mode -> mode.name().equals(gameMode));
    }
}