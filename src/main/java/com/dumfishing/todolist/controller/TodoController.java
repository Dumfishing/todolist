package com.dumfishing.todolist.controller;

import com.dumfishing.todolist.dto.TodoCompletedRequest;
import com.dumfishing.todolist.dto.TodoCreateRequest;
import com.dumfishing.todolist.entity.Todo;
import com.dumfishing.todolist.service.TodoService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/todos")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @GetMapping
    public List<Todo> list(HttpSession session) {
        return todoService.list(currentUserId(session));
    }

    @PostMapping
    public Todo create(@Valid @RequestBody TodoCreateRequest req, HttpSession session) {
        return todoService.create(currentUserId(session), req);
    }

    @GetMapping("/{id}")
    public Todo getById(@PathVariable Long id, HttpSession session) {
        return todoService.getById(currentUserId(session), id);
    }

    @PutMapping("/{id}")
    public Todo update(@PathVariable Long id, @Valid @RequestBody TodoCreateRequest req, HttpSession session) {
        return todoService.update(currentUserId(session), id, req);
    }

    @PatchMapping("/{id}/completed")
    public Todo updateCompleted(@PathVariable Long id,
                                @Valid @RequestBody TodoCompletedRequest req,
                                HttpSession session) {
        return todoService.updateCompleted(currentUserId(session), id, req);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, HttpSession session) {
        todoService.delete(currentUserId(session), id);
    }

    private Long currentUserId(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "not logged in");
        }
        return userId;
    }
}
