package com.wzc.xiaoan.studyByTimer;
import com.wzc.xiaoan.entity.StudyDate;

import com.wzc.xiaoan.entity.XiaoAnUser;
import com.wzc.xiaoan.security.CurrentUser;
import com.wzc.xiaoan.studyByTimer.service.impl.CurrentStudyUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.time.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class TimerRulesTest {
 @Test void boundaryAndDst(){
  var zone=ZoneId.of("America/New_York");
  assertThat(StudyDate.dateAt(Instant.parse("2026-11-12T04:59:59Z"),zone)).isEqualTo(LocalDate.of(2026,11,11));
  assertThat(StudyDate.dateAt(Instant.parse("2026-11-12T05:00:00Z"),zone)).isEqualTo(LocalDate.of(2026,11,12));
  assertThat(StudyDate.dateAt(Instant.parse("2026-03-08T07:59:59Z"),zone)).isEqualTo(LocalDate.of(2026,3,8));
  assertThat(StudyDate.dateAt(Instant.parse("2026-03-08T08:00:00Z"),zone)).isEqualTo(LocalDate.of(2026,3,8));
  assertThat(Duration.between(Instant.parse("2026-11-01T05:30:00Z"),Instant.parse("2026-11-01T06:30:00Z"))).isEqualTo(Duration.ofHours(1));
 }
 @Test void jwtPrincipalAndBasicEntityIdentity(){
  var user=new XiaoAnUser();user.setId(42L);
  var identity=new CurrentStudyUser();
  var principal=new CurrentUser(42L,"a@test.com");
  assertThat(identity.id(new UsernamePasswordAuthenticationToken(principal,null,List.of()))).isEqualTo(42);
  assertThat(identity.id(new UsernamePasswordAuthenticationToken(user,null,List.of()))).isEqualTo(42);
 }
 @Test void missingUnauthenticatedAndStringIdentitiesAreRejected(){
  var identity=new CurrentStudyUser();
  assertThatThrownBy(() -> identity.id(null))
   .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
  assertThatThrownBy(() -> identity.id(UsernamePasswordAuthenticationToken.unauthenticated(new CurrentUser(42L,"a@test.com"),null)))
   .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
  assertThatThrownBy(() -> identity.id(new UsernamePasswordAuthenticationToken("a@test.com",null,List.of())))
   .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
 }
}
