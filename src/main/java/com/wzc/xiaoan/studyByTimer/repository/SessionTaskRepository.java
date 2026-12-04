package com.wzc.xiaoan.studyByTimer.repository;

import com.wzc.xiaoan.entity.SessionTask;
import com.wzc.xiaoan.entity.XiaoAnUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionTaskRepository extends JpaRepository<SessionTask, Long> {

}
