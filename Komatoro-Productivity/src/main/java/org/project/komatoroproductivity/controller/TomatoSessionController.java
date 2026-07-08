package org.project.komatoroproductivity.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.dto.request.tomatoSession.*;
import org.project.komatoroproductivity.dto.response.tomatoSession.TomatoSessionResponse;
import org.project.komatoroproductivity.dto.response.tomatoSession.TomatoSessionRecommendation;
import org.project.komatoroproductivity.service.ITomatoSessionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/sessions")
public class TomatoSessionController {
    private final ITomatoSessionService service;

    public TomatoSessionController(ITomatoSessionService service) {
        this.service = service;
    }

    @Operation(
            summary = "Start a new tomato session for a user",
            description = "Starts a new tomato session for user. If user has an active session, interrupts it and " +
                    "starts a new one"
    )
    @PostMapping("/start")
    public ResponseEntity<?> startTomatoSession(
            @Valid @RequestBody StartSession startSession,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        TomatoSessionResponse createdSession = service.startTomatoSession(userDetails, startSession);

        return ResponseEntity.status(HttpStatus.CREATED).body(createdSession);
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllUserTomatoSessions(
            @AuthenticationPrincipal UserDetails userDetails
    ){
        List<TomatoSessionResponse> allSessions = service.getAllUserSessions(userDetails);
        return ResponseEntity.ok(allSessions);
    }

    @Operation(summary = "Get current active tomato session for a user otherwise empty response")
    @GetMapping("/active")
    public ResponseEntity<?> getCurrentActiveSessionByUser(
            @AuthenticationPrincipal UserDetails userDetails
    ){
        Optional<TomatoSessionResponse> currentRunningSession = service.getCurrentRunningSession(userDetails);

        if (currentRunningSession.isPresent()){
            return ResponseEntity.ok(currentRunningSession.get());
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<?> getSessionById(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        TomatoSessionResponse response = service.getSession(userDetails, sessionId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{sessionId}/pause")
    public ResponseEntity<?> pauseSession(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        TomatoSessionResponse response = service.pauseTomatoSession(userDetails, sessionId);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{sessionId}/resume")
    public ResponseEntity<?> resumeSession(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        TomatoSessionResponse response = service.resumeTomatoSession(userDetails, sessionId);

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Extend a duration of tomato session by 1 minute")
    @PatchMapping("/{sessionId}/extend")
    public ResponseEntity<?> extendTomatoSession(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        TomatoSessionResponse sessionDTO = service.extendTomatoSession(userDetails, sessionId);
        return ResponseEntity.ok(sessionDTO);
    }

    @PatchMapping("/{sessionId}/finish")
    public ResponseEntity<?> finishSession(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
            ){
        service.completeTomatoSession(userDetails, sessionId);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{sessionId}/interrupt")
    public ResponseEntity<?> interruptSession(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        service.interruptTomatoSession(userDetails, sessionId);

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<?> deleteSession(
            @PathVariable("sessionId") @NotNull Long sessionId,
            @AuthenticationPrincipal UserDetails userDetails
    ){
        service.deleteTomatoSession(userDetails, sessionId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/recommendation")
    public ResponseEntity<?> getSessionTypeRecommendation(
            @AuthenticationPrincipal UserDetails userDetails
            ){
        TomatoSessionRecommendation recommendation = service.recommendTomatoSessionType(userDetails);
        return ResponseEntity.ok(recommendation);
    }
}

