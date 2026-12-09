package com.dumfishing.todolist.controller;

import com.dumfishing.todolist.dto.PasswordChangeRequest;
import com.dumfishing.todolist.dto.UserLoginRequest;
import com.dumfishing.todolist.dto.UserRegisterRequest;
import com.dumfishing.todolist.dto.UserUpdateRequest;
import com.dumfishing.todolist.entity.User;
import com.dumfishing.todolist.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public User register(@Valid @RequestBody UserRegisterRequest req) {
        return userService.register(req);
    }

    @PostMapping("/login")
    public User login(@Valid @RequestBody UserLoginRequest req, HttpSession session) {
        return userService.login(req, session);
    }

    @GetMapping("/me")
    public User me(HttpSession session) {
        return userService.getById(currentUserId(session));
    }

    @PutMapping("/me")
    public User updateProfile(@Valid @RequestBody UserUpdateRequest req, HttpSession session) {
        return userService.updateProfile(currentUserId(session), req);
    }

    @PutMapping("/me/password")
    public void changePassword(@Valid @RequestBody PasswordChangeRequest req, HttpSession session) {
        userService.changePassword(currentUserId(session), req);
    }

    @PostMapping("/logout")
    public void logout(HttpSession session) {
        session.invalidate();
    }
    
    private Long currentUserId(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "not logged in");
        }
        return userId;
    }
}
