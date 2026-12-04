package com.dumfishing.todolist.dto;

import jakarta.validation.constraints.NotNull;

public record TodoCompletedRequest(
        @NotNull(message = "completed 不能为空")
        Boolean completed
) {
}