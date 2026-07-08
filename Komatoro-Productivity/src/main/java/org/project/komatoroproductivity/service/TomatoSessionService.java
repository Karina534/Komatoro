package org.project.komatoroproductivity.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.project.komatoroproductivity.dto.request.tomatoSession.StartSession;
import org.project.komatoroproductivity.dto.response.tomatoSession.TomatoSessionRecommendation;
import org.project.komatoroproductivity.dto.response.tomatoSession.TomatoSessionResponse;
import org.project.komatoroproductivity.dto.response.user.UserSettings;
import org.project.komatoroproductivity.exception.InvalidSessionStatusException;
import org.project.komatoroproductivity.exception.NotFoundException;
import org.project.komatoroproductivity.exception.OwningDeniedException;
import org.project.komatoroproductivity.exception.RunningSessionAlreadyExistException;
import org.project.komatoroproductivity.exception.SessionParametrValidationException;
import org.project.komatoroproductivity.exception.TaskIsCompletedException;
import org.project.komatoroproductivity.model.Folder;
import org.project.komatoroproductivity.model.Task;
import org.project.komatoroproductivity.model.TomatoSession;
import org.project.komatoroproductivity.model.TomatoSessionEvent;
import org.project.komatoroproductivity.model.TomatoSessionEventType;
import org.project.komatoroproductivity.model.TomatoStatus;
import org.project.komatoroproductivity.model.TomatoType;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.model.UserDailyStats;
import org.project.komatoroproductivity.repository.ITaskRepository;
import org.project.komatoroproductivity.repository.ITomatoSessionEventRepo;
import org.project.komatoroproductivity.repository.ITomatoSessionRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Transactional
@RequiredArgsConstructor
@Service
public class TomatoSessionService implements ITomatoSessionService {
    private static final int MAX_SESSION_MINUTES = 480;

    private final ITomatoSessionRepository tomatoSessionRepository;
    private final ITomatoSessionEventRepo tomatoSessionEventRepo;
    private final ITaskRepository taskRepository;
    private final IUserService userService;
    private final IUserSettingsService userSettingsService;
    private final IUserDailyStatsService userDailyStatsService;
    private final IFolderDailyStatsService folderDailyStatsService;

    @Override
    public TomatoSessionResponse startTomatoSession(UserDetails userDetails, StartSession sessionDTO) {
        User user = userService.getUserFromUserDetails(userDetails);
        Long userId = user.getId();

        if (isAnyRunningTomatoSession(userId)) {
            throw new RunningSessionAlreadyExistException(userId);
        }

        Task task = null;
        if (sessionDTO.taskId() != null) {
            task = taskRepository.findById(sessionDTO.taskId())
                    .orElseThrow(() -> new NotFoundException(sessionDTO.taskId(), Task.class));
            if (!Objects.equals(task.getUser(), user)) {
                throw new OwningDeniedException();
            }
            if (!task.isActive()) {
                throw new TaskIsCompletedException(sessionDTO.taskId());
            }
        }

        Integer intendedMinutes = sessionDTO.intendedMinutes() != null
                ? sessionDTO.intendedMinutes()
                : decideIntendedMinutes(userId);

        Instant now = Instant.now();
        TomatoSession session = new TomatoSession();
        session.setUser(user);
        session.setTask(task);
        session.setFolder(task == null ? null : task.getFolder());
        session.setFolderIdCopy(session.getFolder() == null ? null : session.getFolder().getId());
        session.setType(task == null ? TomatoType.TIMER : TomatoType.TASK);
        session.setStatus(TomatoStatus.RUNNING);
        session.setStartTime(now);
        session.setLastResumeTime(now);
        session.setIntendedMinutes(intendedMinutes);

        TomatoSession saved = tomatoSessionRepository.save(session);
        recordEventIfNeeded(saved, user, TomatoSessionEventType.RUN, 0);
        return createResponseDTO(saved);
    }

    @Override
    public TomatoSessionResponse pauseTomatoSession(UserDetails userDetails, Long sessionId) {
        User user = userService.getUserFromUserDetails(userDetails);
        TomatoSession session = loadOwnedSession(sessionId, user);

        if (session.getStatus() != TomatoStatus.RUNNING) {
            throw new InvalidSessionStatusException(session.getId(), session.getStatus());
        }

        Instant now = Instant.now();
        int activeSeconds = getRunningDurationSeconds(session, now);
        int activeMinutes = Math.toIntExact(Duration.ofSeconds(activeSeconds).toMinutes());
        boolean workSession = isWorkType(session.getType());

        session.setStatus(TomatoStatus.PAUSED);
        session.setPauseCount(session.getPauseCount() + 1);
        session.setTotalActiveMinutes(session.getTotalActiveMinutes() + activeMinutes);

        TomatoSession saved = tomatoSessionRepository.save(session);
        if (workSession) {
            recordEventIfNeeded(saved, user, TomatoSessionEventType.PAUSE, activeSeconds);
            applyUsageStats(saved, user, activeMinutes, 0, 0, 1, 0, 0, now);
        }

        return createResponseDTO(saved);
    }

    @Override
    public TomatoSessionResponse resumeTomatoSession(UserDetails userDetails, Long sessionId) {
        User user = userService.getUserFromUserDetails(userDetails);
        TomatoSession session = loadOwnedSession(sessionId, user);

        if (session.getStatus() != TomatoStatus.PAUSED) {
            throw new InvalidSessionStatusException(session.getId(), session.getStatus());
        }
        if (isAnyRunningTomatoSession(user.getId())) {
            throw new RunningSessionAlreadyExistException(user.getId());
        }

        Instant now = Instant.now();
        int pauseSeconds = getPauseDurationSeconds(session, now);
        int pauseMinutes = Math.toIntExact(Duration.ofSeconds(pauseSeconds).toMinutes());
        boolean workSession = isWorkType(session.getType());

        session.setStatus(TomatoStatus.RUNNING);
        session.setLastResumeTime(now);
        session.setPauseMinutes(session.getPauseMinutes() + pauseMinutes);

        TomatoSession saved = tomatoSessionRepository.save(session);
        if (workSession) {
            recordEventIfNeeded(saved, user, TomatoSessionEventType.RESUME, pauseSeconds);
            applyUsageStats(saved, user, 0, 0, 0, 0, pauseMinutes, 0, now);
        }

        return createResponseDTO(saved);
    }

    @Override
    public TomatoSessionResponse extendTomatoSession(UserDetails userDetails, Long sessionId) {
        User user = userService.getUserFromUserDetails(userDetails);
        TomatoSession session = loadOwnedSession(sessionId, user);

        if (session.getStatus() != TomatoStatus.RUNNING && session.getStatus() != TomatoStatus.PAUSED) {
            throw new InvalidSessionStatusException(session.getId(), session.getStatus());
        }

        session.setIntendedMinutes(countNewIntendedMinutes(session.getIntendedMinutes(), 1));
        TomatoSession saved = tomatoSessionRepository.save(session);
        return createResponseDTO(saved);
    }

    @Override
    public TomatoSessionResponse completeTomatoSession(UserDetails userDetails, Long sessionId) {
        return finishSession(userDetails, sessionId, TomatoStatus.COMPLETED, TomatoSessionEventType.COMPLETE);
    }

    @Override
    public TomatoSessionResponse interruptTomatoSession(UserDetails userDetails, Long sessionId) {
        return finishSession(userDetails, sessionId, TomatoStatus.INTERRUPTED, TomatoSessionEventType.INTERRUPT);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<TomatoSessionResponse> getCurrentRunningSession(UserDetails userDetails) {
        User user = userService.getUserFromUserDetails(userDetails);
        return tomatoSessionRepository.findTomatoSessionByUser_IdAndStatus(user.getId(), TomatoStatus.RUNNING)
                .map(this::createResponseDTO);
    }

    @Transactional(readOnly = true)
    @Override
    public TomatoSessionResponse getSession(UserDetails userDetails, Long sessionId) {
        User user = userService.getUserFromUserDetails(userDetails);
        return createResponseDTO(loadOwnedSession(sessionId, user));
    }

    @Override
    public void deleteTomatoSession(UserDetails userDetails, Long sessionId) {
        User user = userService.getUserFromUserDetails(userDetails);
        tomatoSessionRepository.delete(loadOwnedSession(sessionId, user));
    }

    @Transactional(readOnly = true)
    @Override
    public boolean isAnyRunningTomatoSession(Long userId) {
        return tomatoSessionRepository.findTomatoSessionByUser_IdAndStatus(userId, TomatoStatus.RUNNING).isPresent();
    }

    @Transactional(readOnly = true)
    @Override
    public List<TomatoSessionResponse> getAllUserSessions(UserDetails userDetails) {
        User user = userService.getUserFromUserDetails(userDetails);
        return tomatoSessionRepository.findByUser_Id(user.getId()).stream()
                .map(this::createResponseDTO)
                .toList();
    }

    @Override
    public TomatoSessionRecommendation recommendTomatoSessionType(UserDetails userDetails) {
        User user = userService.getUserFromUserDetails(userDetails);
        Long userId = user.getId();

        UserSettings settings = userSettingsService.get(userId);

        Optional<TomatoSession> lastTomato = tomatoSessionRepository.findFirstByUser_IdAndStatusInOrderByStartTimeDesc(
                userId,
                List.of(TomatoStatus.COMPLETED, TomatoStatus.INTERRUPTED));

        if (lastTomato.isEmpty()
                || isBreakType(lastTomato.get().getType())) {
            return new TomatoSessionRecommendation(TomatoType.TIMER);
        }

        if (isWorkType(lastTomato.get().getType())) {
            if (settings.longBreakInterval() != null && settings.longBreakInterval() > 0) {
                UserDailyStats todayStats = userDailyStatsService.getOrCreateBasic(user, LocalDate.now());
                return new TomatoSessionRecommendation(
                        todayStats.getPomodoroCount() % settings.longBreakInterval() == 0
                                ? TomatoType.LONG_BREAK
                                : TomatoType.SHORT_BREAK
                );
            }
            return new TomatoSessionRecommendation(TomatoType.SHORT_BREAK);
        }

        return new TomatoSessionRecommendation(TomatoType.TIMER);
    }

    private TomatoSessionResponse finishSession(UserDetails userDetails,
                                                Long sessionId,
                                                TomatoStatus finalStatus,
                                                TomatoSessionEventType eventType) {
        User user = userService.getUserFromUserDetails(userDetails);
        TomatoSession session = loadOwnedSession(sessionId, user);

        if (session.getStatus() != TomatoStatus.RUNNING && session.getStatus() != TomatoStatus.PAUSED) {
            throw new InvalidSessionStatusException(session.getId(), session.getStatus());
        }

        Instant now = Instant.now();
        boolean wasRunning = session.getStatus() == TomatoStatus.RUNNING;
        int activeSeconds = wasRunning ? getRunningDurationSeconds(session, now) : 0;
        int pauseSeconds = wasRunning ? 0 : getPauseDurationSeconds(session, now);

        int activeMinutes = Math.toIntExact(Duration.ofSeconds(activeSeconds).toMinutes());
        int pauseMinutes = Math.toIntExact(Duration.ofSeconds(pauseSeconds).toMinutes());
        boolean workSession = isWorkType(session.getType());

        if (wasRunning) {
            session.setTotalActiveMinutes(session.getTotalActiveMinutes() + activeMinutes);
        } else {
            session.setPauseMinutes(session.getPauseMinutes() + pauseMinutes);
        }

        session.setEndTime(now);
        session.setStatus(finalStatus);

        TomatoSession saved = tomatoSessionRepository.save(session);

        if (workSession) {
            int pomodoroAdd = eventType == TomatoSessionEventType.COMPLETE ? 1 : 0;
            int interruptionAdd = eventType == TomatoSessionEventType.INTERRUPT ? 1 : 0;
            int focusAdd = wasRunning ? activeMinutes : 0;
            int pauseAdd = wasRunning ? 0 : pauseMinutes;

            recordEventIfNeeded(saved, user, eventType, wasRunning ? activeSeconds : pauseSeconds);
            applyUsageStats(saved, user, focusAdd, pomodoroAdd, interruptionAdd, 0, pauseAdd, 0, now);
        } else {
            int restMinutes = saved.getTotalActiveMinutes();
            applyUsageStats(saved, user, 0, 0, 0, 0, 0, restMinutes, now);
        }

        return createResponseDTO(saved);
    }

    private void applyUsageStats(TomatoSession session,
                                 User user,
                                 int focusMinutesAdd,
                                 int pomodoroAdd,
                                 int interruptionsAdd,
                                 int pauseCountAdd,
                                 int pauseMinutesAdd,
                                 int restTimeAdd,
                                 Instant now) {
        LocalDate date = now.atZone(java.time.ZoneId.systemDefault()).toLocalDate();

        userDailyStatsService.increase(
                user,
                date,
                pomodoroAdd == 0 ? null : pomodoroAdd,
                focusMinutesAdd == 0 ? null : focusMinutesAdd,
                interruptionsAdd == 0 ? null : interruptionsAdd,
                pauseCountAdd == 0 ? null : pauseCountAdd,
                pauseMinutesAdd == 0 ? null : pauseMinutesAdd,
                restTimeAdd == 0 ? null : restTimeAdd
        );

        Folder folder = session.getFolder();
        if (folder != null && isWorkType(session.getType())) {
            folderDailyStatsService.increase(
                    user,
                    folder,
                    date,
                    pomodoroAdd == 0 ? null : pomodoroAdd,
                    focusMinutesAdd == 0 ? null : focusMinutesAdd,
                    interruptionsAdd == 0 ? null : interruptionsAdd,
                    pauseCountAdd == 0 ? null : pauseCountAdd,
                    pauseMinutesAdd == 0 ? null : pauseMinutesAdd
            );
        }
    }

    private void recordEventIfNeeded(TomatoSession session, User user, TomatoSessionEventType eventType, int durationSeconds) {
        if (!isWorkType(session.getType())) {
            return;
        }

        TomatoSessionEvent event = new TomatoSessionEvent();
        event.setTomatoSession(session);
        event.setUser(user);
        event.setTaskIdCopy(session.getTask() == null ? null : session.getTask().getId());
        event.setFolderIdCopy(session.getFolder() == null ? null : session.getFolder().getId());
        event.setEventType(eventType);
        event.setDurationSeconds(Math.max(durationSeconds, 0));
        tomatoSessionEventRepo.save(event);
    }

    private TomatoSession loadOwnedSession(Long sessionId, User user) {
        TomatoSession session = tomatoSessionRepository.findById(sessionId)
                .orElseThrow(() -> new NotFoundException(sessionId, TomatoSession.class));
        if (!Objects.equals(session.getUser(), user)) {
            throw new OwningDeniedException();
        }
        return session;
    }

    private int getRunningDurationSeconds(TomatoSession session, Instant now) {
        if (session.getLastResumeTime() == null) {
            return 0;
        }
        return Math.toIntExact(ChronoUnit.SECONDS.between(session.getLastResumeTime(), now));
    }

    private int getPauseDurationSeconds(TomatoSession session, Instant now) {
        return tomatoSessionEventRepo
                .findFirstByTomatoSession_IdAndEventTypeOrderByCreatedAtDesc(session.getId(), TomatoSessionEventType.PAUSE)
                .map(event -> Math.toIntExact(ChronoUnit.SECONDS.between(event.getCreatedAt(), now)))
                .orElse(0);
    }

    private Integer decideIntendedMinutes(Long userId) {
        UserSettings settings = userSettingsService.get(userId);
        return settings.pomodoroMinutes();
    }

    private Integer countNewIntendedMinutes(Integer intendedMinutes, Integer addMinutes) {
        Integer toAddMinutes = addMinutes == null ? 1 : addMinutes;
        Integer newIntendedMinutes = intendedMinutes + toAddMinutes;

        if (newIntendedMinutes > MAX_SESSION_MINUTES) {
            throw new SessionParametrValidationException(String.valueOf(newIntendedMinutes));
        }

        return newIntendedMinutes;
    }

    private boolean isWorkType(TomatoType type) {
        return type == TomatoType.TASK || type == TomatoType.TIMER;
    }

    private boolean isBreakType(TomatoType type) {
        return type == TomatoType.SHORT_BREAK || type == TomatoType.LONG_BREAK;
    }

    private TomatoSessionResponse createResponseDTO(TomatoSession session) {
        return new TomatoSessionResponse(
                session.getId(),
                session.getUser().getId(),
                session.getTask() == null ? null : session.getTask().getId(),
                session.getType(),
                session.getCreatedAt(),
                session.getStartTime(),
                session.getEndTime(),
                session.getIntendedMinutes(),
                session.getStatus(),
                session.getTotalActiveMinutes(),
                session.getLastResumeTime()
        );
    }
}
