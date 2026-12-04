package com.wzc.xiaoan.auth.dto;
import com.wzc.xiaoan.entity.XiaoAnUser;
public record UserDto(Long userId, String name, String email, String mobileNumber, String role) {
    public static UserDto from(XiaoAnUser user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getMobileNumber(), "ROLE_USER");
    }
}
