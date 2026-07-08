package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.dto.request.tomatoSession.*;
import org.project.komatoroproductivity.dto.response.tomatoSession.TomatoSessionResponse;
import org.project.komatoroproductivity.dto.response.tomatoSession.TomatoSessionRecommendation;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;


public interface ITomatoSessionService {
    TomatoSessionResponse startTomatoSession(UserDetails userDetails, StartSession sessionDTO);
    TomatoSessionResponse pauseTomatoSession(UserDetails userDetails, Long sessionId);
    TomatoSessionResponse resumeTomatoSession(UserDetails userDetails, Long sessionId);
    TomatoSessionResponse extendTomatoSession(UserDetails userDetails, Long sessionId);
    TomatoSessionResponse completeTomatoSession(UserDetails userDetails, Long sessionId);
    TomatoSessionResponse interruptTomatoSession(UserDetails userDetails, Long sessionId);
    Optional<TomatoSessionResponse> getCurrentRunningSession(UserDetails userDetails);
    TomatoSessionResponse getSession(UserDetails userDetails, Long sessionId);
    void deleteTomatoSession(UserDetails userDetails, Long sessionId);
    boolean isAnyRunningTomatoSession(Long userId);
    List<TomatoSessionResponse> getAllUserSessions(UserDetails userDetails);
    TomatoSessionRecommendation recommendTomatoSessionType(UserDetails userDetails);
}

