package com.wzc.xiaoan.auth.repository;

import com.wzc.xiaoan.entity.XiaoAnUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface XiaoAnUserRepository extends JpaRepository<XiaoAnUser, Long> {
    Optional<XiaoAnUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from XiaoAnUser u where u.id = :id")
    Optional<XiaoAnUser> lockById(@org.springframework.data.repository.query.Param("id") Long id);
    boolean existsByMobileNumber(String mobileNumber);
}
