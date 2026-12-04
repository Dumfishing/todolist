package com.dumfishing.todolist.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Size(max = 32, message = "昵称最长 32") String nickname,
        @Email(message = "邮箱格式不正确") @Size(max = 128, message = "邮箱最长 128") String email
) {
}
