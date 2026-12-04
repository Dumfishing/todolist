package com.dumfishing.todolist.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dumfishing.todolist.dto.PasswordChangeRequest;
import com.dumfishing.todolist.dto.UserLoginRequest;
import com.dumfishing.todolist.dto.UserRegisterRequest;
import com.dumfishing.todolist.dto.UserUpdateRequest;
import com.dumfishing.todolist.entity.User;
import com.dumfishing.todolist.mapper.UserMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(UserRegisterRequest req) {
        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.username()));
        if (exists > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "username already exists");
        }

        User user = new User();
        user.setUsername(req.username());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname());
        userMapper.insert(user);
        return userMapper.selectById(user.getId());
    }

    public User login(UserLoginRequest req, HttpSession session) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.username()));
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "username or password incorrect");
        }
        session.setAttribute("userId", user.getId());
        return user;
    }

    public User getById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user " + id + " not found");
        }
        return user;
    }

    public User updateProfile(Long userId, UserUpdateRequest req) {
        User user = getById(userId);
        user.setNickname(req.nickname());
        user.setEmail(req.email());
        userMapper.updateById(user);
        return userMapper.selectById(userId);
    }

    public void changePassword(Long userId, PasswordChangeRequest req) {
        User user = getById(userId);
        if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "old password incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userMapper.updateById(user);
    }
}
