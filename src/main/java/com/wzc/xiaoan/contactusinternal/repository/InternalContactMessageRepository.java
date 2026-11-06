package com.wzc.xiaoan.contactusinternal.repository;

import com.wzc.xiaoan.contactusinternal.entity.InternalContactMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InternalContactMessageRepository extends JpaRepository<InternalContactMessage, Long> {
}
