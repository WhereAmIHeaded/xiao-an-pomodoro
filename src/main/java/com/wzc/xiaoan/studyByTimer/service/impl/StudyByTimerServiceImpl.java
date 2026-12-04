package com.wzc.xiaoan.studyByTimer.service.impl;

import com.wzc.xiaoan.auth.repository.XiaoAnUserRepository;
import com.wzc.xiaoan.dto.*;
import com.wzc.xiaoan.entity.*;
import com.wzc.xiaoan.studyByTimer.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

/** Stores completed local drafts. No server-side running timer or pause accounting. */
@Service
public class StudyByTimerServiceImpl {
    private final StudyDateRepository days;
    private final TaskRepository tasks;
    private final StudySessionRepository sessions;
    private final XiaoAnUserRepository users;
    public StudyByTimerServiceImpl(StudyDateRepository days, TaskRepository tasks,
            StudySessionRepository sessions, XiaoAnUserRepository users) {
        this.days=days; this.tasks=tasks; this.sessions=sessions; this.users=users;
    }
    private XiaoAnUser lock(Long userId) {
        return users.lockById(userId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }
    private StudySession owned(Long userId, Long id) {
        return sessions.findByIdAndStudyDateUserId(id,userId)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }
    private StudyDate day(XiaoAnUser user, LocalDate date) {
        return days.findByUserIdAndLocalDate(user.getId(),date).orElseGet(() -> {
            var d=new StudyDate(); d.setUser(user); d.setLocalDate(date); return days.save(d);
        });
    }
    @Transactional
    public SessionResponse save(Long userId, SaveSessionDto request) {
        XiaoAnUser user=lock(userId);
        var existing=sessions.findBySubmissionIdAndStudyDateUserId(request.submissionId().toString(),userId);
        // Retries return the original record, even if the response to the first save was lost.
        if(existing.isPresent()) return response(existing.get());
        var s=new StudySession(); s.setSubmissionId(request.submissionId().toString());
        s.setStudyDate(day(user,request.studyDate()));
        s.setTotalStudyTime(duration(request.studyMillis()));
        s.setMessage(request.message()); s.setStudyStatus(request.studyStatus());
        replaceTasks(userId,s,request.tasks());
        adjust(user,s.getTotalStudyTime().toSeconds());
        return response(sessions.saveAndFlush(s));
    }
    @Transactional(readOnly=true)
    public SessionResponse submission(Long userId, String submissionId) {
        return response(sessions.findBySubmissionIdAndStudyDateUserId(submissionId,userId)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND)));
    }
    @Transactional(readOnly=true)
    public SessionResponse get(Long userId, Long id) { return response(owned(userId,id)); }
    @Transactional
    public SessionResponse updateSession(Long userId, Long id, UpdateSessionRequestDto request) {
        var user=lock(userId); var s=owned(userId,id);
        long previous=s.getTotalStudyTime().toSeconds();
        if(request.studyDate()!=null) s.setStudyDate(day(user,request.studyDate()));
        if(request.studyMillis()!=null) s.setTotalStudyTime(duration(request.studyMillis()));
        if(request.message()!=null) s.setMessage(request.message());
        if(request.studyStatus()!=null) s.setStudyStatus(request.studyStatus());
        if(Boolean.TRUE.equals(request.clearMessage())) s.setMessage(null);
        if(Boolean.TRUE.equals(request.clearStudyStatus())) s.setStudyStatus(null);
        if(request.tasks()!=null) replaceTasks(userId,s,request.tasks());
        validateTasks(s);
        adjust(user,Math.subtractExact(s.getTotalStudyTime().toSeconds(),previous));
        return response(sessions.saveAndFlush(s));
    }
    @Transactional
    public SessionResponse editSession(Long userId, Long id, EditSessionRequestDto request) {
        lock(userId); var s=owned(userId,id);
        s.setMessage(request.message()); s.setStudyStatus(request.studyStatus()); return response(s);
    }
    @Transactional
    public void deleteSession(Long userId, Long id) {
        var user=lock(userId); var s=owned(userId,id);
        adjust(user,-s.getTotalStudyTime().toSeconds());
        for(var link:new ArrayList<>(s.getSessionTasks())) s.removeTask(link);
        sessions.delete(s);
    }
    private Duration duration(long millis) {
        if(millis<0 || millis>9007199254L) throw new ResponseStatusException(BAD_REQUEST,"Invalid duration");
        return Duration.ofMillis(millis);
    }
    private void replaceTasks(Long userId, StudySession s, List<SaveSessionDto.TaskTime> edits) {
        var ids=new HashSet<Long>();
        for(var edit:edits) {
            if(!ids.add(edit.taskId())) throw new ResponseStatusException(BAD_REQUEST,"Duplicate task");
            var task=tasks.findByIdAndUserId(edit.taskId(),userId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
            var link=s.getSessionTasks().stream().filter(t -> t.getTask().getId().equals(edit.taskId())).findFirst().orElse(null);
            if(link==null) { link=new SessionTask(); link.setTask(task); s.addTask(link); }
            link.setTotalStudyTime(duration(edit.studyMillis()));
        }
        for(var link:new ArrayList<>(s.getSessionTasks()))
            if(!ids.contains(link.getTask().getId())) s.removeTask(link);
        validateTasks(s);
    }
    private void validateTasks(StudySession s) {
        Duration total=Duration.ZERO;
        for(var link:s.getSessionTasks()) total=total.plus(link.getTotalStudyTime());
        if(total.compareTo(s.getTotalStudyTime())>0)
            throw new ResponseStatusException(BAD_REQUEST,"Task durations exceed session duration");
    }
    private void adjust(XiaoAnUser user,long delta) {
        try {
            long total=Math.addExact(user.getTotalStudyTime(),delta);
            if(total<0) throw new ResponseStatusException(CONFLICT,"Inconsistent study total");
            user.setTotalStudyTime(total);
        } catch(ArithmeticException e) { throw new ResponseStatusException(CONFLICT,"Study total overflow"); }
    }
    /** Compatibility response fields for timestamps/pause are null/zero; no such data is stored. */
    public SessionResponse response(StudySession s) {
        return new SessionResponse(s.getId(),"ENDED",s.getStudyDate().getLocalDate(),null,null,null,
            s.getTotalStudyTime().toNanos(),0,s.getMessage(),s.getStudyStatus(),null,
            s.getSessionTasks().stream().map(t -> new SessionTaskResponse(t.getId(),t.getTask().getId(),
                null,null,t.getTotalStudyTime().toNanos(),0)).toList());
    }
}
