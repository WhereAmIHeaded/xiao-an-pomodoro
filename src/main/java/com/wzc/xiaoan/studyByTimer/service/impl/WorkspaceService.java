package com.wzc.xiaoan.studyByTimer.service.impl;

import com.wzc.xiaoan.auth.repository.XiaoAnUserRepository;
import com.wzc.xiaoan.dto.SessionResponse;
import com.wzc.xiaoan.dto.WorkspaceDtos.*;
import com.wzc.xiaoan.entity.Task;
import com.wzc.xiaoan.enums.TaskStatus;
import com.wzc.xiaoan.studyByTimer.repository.StudySessionRepository;
import com.wzc.xiaoan.studyByTimer.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class WorkspaceService {
    private final TaskRepository tasks;
    private final StudySessionRepository sessions;
    private final XiaoAnUserRepository users;
    private final StudyByTimerServiceImpl timer;
    private final Clock clock;
    public WorkspaceService(TaskRepository tasks, StudySessionRepository sessions,
                            XiaoAnUserRepository users, StudyByTimerServiceImpl timer, Clock clock) {
        this.tasks = tasks; this.sessions = sessions; this.users = users; this.timer = timer; this.clock = clock;
    }
    private Task ownedTask(Long userId, Long id) {
        return tasks.findByIdAndUserId(id, userId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }
    private TaskInfo info(Task task) { return new TaskInfo(task.getId(), task.getTaskName(), task.getTaskStatus(), task.getCompletedDateTime(), task.getSessionTasks().stream().mapToLong(t -> t.getTotalStudyTime().toNanos()).sum()); }
    public List<TaskInfo> tasks(Long userId) { return tasks.findByUserIdOrderByIdDesc(userId).stream().map(this::info).toList(); }
    @Transactional
    public TaskInfo create(Long userId, CreateTask request) {
        var user = users.lockById(userId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        String name = request.name().strip();
        if (name.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "Task name cannot be blank");
        if (tasks.findByUserIdAndTaskName(userId, name).isPresent()) throw new ResponseStatusException(CONFLICT, "A task with this name already exists");
        Task task = new Task(); task.setUser(user); task.setTaskName(name);
        return info(tasks.saveAndFlush(task));
    }
    @Transactional
    public TaskInfo status(Long userId, Long id, ChangeTaskStatus request) {
        users.lockById(userId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        Task task = ownedTask(userId, id);
        if (task.getTaskStatus() != request.status()) {
            task.setTaskStatus(request.status());
            task.setCompletedDateTime(request.status() == TaskStatus.COMPLETED ? LocalDateTime.ofInstant(clock.instant(), ZoneId.of("UTC")) : null);
        }
        return info(task);
    }
    @Transactional
    public TaskInfo rename(Long userId, Long id, CreateTask request) {
        users.lockById(userId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        Task task = ownedTask(userId, id);
        String name = request.name().strip();
        if (name.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "Task name cannot be blank");
        tasks.findByUserIdAndTaskName(userId, name).filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new ResponseStatusException(CONFLICT, "A task with this name already exists"); });
        task.setTaskName(name);
        return info(task);
    }
    @Transactional
    public void delete(Long userId, Long id) {
        users.lockById(userId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        Task task = ownedTask(userId, id);
        // Removing links leaves each session's accumulated total unchanged.
        for (var link : new ArrayList<>(task.getSessionTasks())) link.getStudySession().removeTask(link);
        sessions.flush();
        tasks.delete(task);
    }
    public CalendarInfo calendar(Long userId, String timezone) {
        ZoneId zone;
        try { zone = ZoneId.of(timezone); } catch (Exception ex) { throw new ResponseStatusException(BAD_REQUEST, "Invalid timezone"); }
        Instant now = clock.instant();
        Map<LocalDate, List<SessionResponse>> byDate = new TreeMap<>();
        sessions.findByStudyDateUserIdOrderByIdDesc(userId).forEach(s ->
            byDate.computeIfAbsent(s.getStudyDate().getLocalDate(), key -> new ArrayList<>()).add(timer.response(s)));
        List<DayInfo> days = byDate.entrySet().stream().map(e -> new DayInfo(e.getKey(), e.getValue().size(), e.getValue().stream().mapToLong(SessionResponse::studyNanos).sum())).toList();
        return new CalendarInfo(days, currentStreak(days, LocalDate.ofInstant(now, zone)), longestStreak(days));
    }
    static int currentStreak(List<DayInfo> days, LocalDate today) {
        var dates = days.stream().map(DayInfo::date).collect(Collectors.toSet());
        LocalDate cursor = dates.contains(today) ? today : today.minusDays(1);
        int count = 0; while (dates.contains(cursor)) { count++; cursor = cursor.minusDays(1); } return count;
    }
    static int longestStreak(List<DayInfo> days) {
        int longest = 0, run = 0; LocalDate previous = null;
        for (LocalDate day : days.stream().map(DayInfo::date).distinct().sorted().toList()) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            longest = Math.max(longest, run); previous = day;
        }
        return longest;
    }
    public List<SessionResponse> day(Long userId, LocalDate date) {
        return sessions.findByStudyDateUserIdAndStudyDateLocalDateOrderByIdDesc(userId, date).stream().map(s -> timer.response(s)).toList();
    }
    public TaskDetails details(Long userId, Long id) {
        TaskInfo task = info(ownedTask(userId, id));
        List<SessionResponse> records = sessions.findDistinctByStudyDateUserIdAndSessionTasksTaskIdOrderByIdDesc(userId, id).stream().map(s -> timer.response(s)).toList();
        Map<LocalDate, long[]> days = new TreeMap<>(Comparator.reverseOrder());
        long total = 0, paused = 0; int segments = 0; Instant first = null, last = null;
        for (var session : records) {
            var values = days.computeIfAbsent(session.studyDate(), key -> new long[4]); values[0]++;
            for (var segment : session.sessionTasks()) if (segment.taskId().equals(id)) {
                values[1]++; values[2] += segment.studyNanos(); values[3] += segment.pauseNanos();
                total += segment.studyNanos(); paused += segment.pauseNanos(); segments++;

            }
        }
        List<TaskDay> history = days.entrySet().stream().map(e -> new TaskDay(e.getKey(), (int)e.getValue()[0], (int)e.getValue()[1], e.getValue()[2], e.getValue()[3])).toList();
        return new TaskDetails(task, records.size(), segments, days.size(), total, paused, first, last, history, records);
    }
}
