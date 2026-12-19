package com.zhilan.service;

import com.zhilan.common.BizException;
import com.zhilan.dto.AuthDtos;
import com.zhilan.entity.User;
import com.zhilan.entity.UserProfile;
import com.zhilan.mapper.ProfileMapper;
import com.zhilan.mapper.UserMapper;
import com.zhilan.security.JwtService;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserMapper userMapper;
    private final ProfileMapper profileMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LogService logService;

    @Transactional
    public AuthDtos.UserVO register(AuthDtos.RegisterRequest req) {
        String username = req.username().trim();
        if (userMapper.findByUsername(username) != null) {
            throw new BizException("账号已存在，换一个试试");
        }
        if (!req.password().matches("^(?=.*[A-Za-z])(?=.*\\d).{8,32}$")) {
            throw new BizException("密码需为 8-32 位，且同时包含字母和数字");
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname().trim());
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setMajor("计算机科学与技术");
        profile.setFoundation("");
        profile.setGoal("");
        profile.setLearningStyle("");
        profile.setWeakPoints("[]");
        profile.setStrengths("[]");
        profile.setDailyMinutes(60);
        profile.setCourseFocus("数据结构与算法");
        profile.setVersion(1);
        profileMapper.insert(profile);

        logService.log(user.getId(), "AUTH", "REGISTER", "注册账号 " + username);
        String token = jwtService.createToken(user.getId(), user.getUsername(), user.getRole());
        return toVO(user, token);
    }

    public AuthDtos.UserVO login(AuthDtos.LoginRequest req) {
        String username = req.username().trim();
        User user = userMapper.findByUsername(username);
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BizException(400, "账号或密码不正确");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已被停用，请联系管理员");
        }
        String token = jwtService.createToken(user.getId(), user.getUsername(), user.getRole());
        logService.log(user.getId(), "AUTH", "LOGIN", "登录系统");
        return toVO(user, token);
    }

    public AuthDtos.UserVO me() {
        User user = userMapper.findById(SecurityUtils.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        return toVO(user, null);
    }

    public void changePassword(AuthDtos.ChangePasswordRequest req) {
        Long userId = SecurityUtils.userId();
        User user = userMapper.findById(userId);
        if (user == null || !passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw new BizException("原密码不正确");
        }
        if (!req.newPassword().matches("^(?=.*[A-Za-z])(?=.*\\d).{8,32}$")) {
            throw new BizException("新密码需为 8-32 位，且同时包含字母和数字");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(req.newPassword()));
        logService.log(userId, "AUTH", "PASSWORD", "修改登录密码");
    }

    private AuthDtos.UserVO toVO(User user, String token) {
        return new AuthDtos.UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getRole(), user.getAvatar(), token);
    }
}