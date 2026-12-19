package com.zhilan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public record RegisterRequest(
            @NotBlank(message = "请输入账号")
            @Size(min = 3, max = 30, message = "账号长度需为 3-30 位")
            @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "账号只能包含字母、数字和下划线")
            String username,
            @NotBlank(message = "请输入密码")
            @Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
            String password,
            @NotBlank(message = "请输入昵称")
            @Size(max = 30, message = "昵称最多 30 个字")
            String nickname) {
    }

    public record LoginRequest(
            @NotBlank(message = "请输入账号") String username,
            @NotBlank(message = "请输入密码") String password) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "请输入原密码") String oldPassword,
            @NotBlank(message = "请输入新密码")
            @Size(min = 6, max = 32, message = "新密码长度需为 6-32 位") String newPassword) {
    }

    public record UserVO(Long id, String username, String nickname, String email, String role,
                         String avatar, String token) {
    }
}