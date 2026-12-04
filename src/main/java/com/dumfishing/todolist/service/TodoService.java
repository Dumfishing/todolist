package com.dumfishing.todolist.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dumfishing.todolist.dto.TodoCompletedRequest;
import com.dumfishing.todolist.dto.TodoCreateRequest;
import com.dumfishing.todolist.entity.Todo;
import com.dumfishing.todolist.mapper.TodoMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TodoService {

    private final TodoMapper todoMapper;

    public TodoService(TodoMapper todoMapper) {
        this.todoMapper = todoMapper;
    }

    public List<Todo> list(Long userId) {
        return todoMapper.selectList(new LambdaQueryWrapper<Todo>()
                .eq(Todo::getUserId, userId)
                .orderByDesc(Todo::getCreatedAt));
    }

    public Todo create(Long userId, TodoCreateRequest req) {
        Todo todo = new Todo();
        todo.setUserId(userId);
        todo.setTitle(req.title());
        todo.setContent(req.content());
        todo.setCompleted(false);
        todoMapper.insert(todo);
        return todoMapper.selectById(todo.getId());
    }

    public Todo getById(Long userId, Long id) {
        return requireOwned(userId, id);
    }

    public Todo update(Long userId, Long id, TodoCreateRequest req) {
        Todo exist = requireOwned(userId, id);
        exist.setTitle(req.title());
        exist.setContent(req.content());
        todoMapper.updateById(exist);
        return todoMapper.selectById(id);
    }

    public Todo updateCompleted(Long userId, Long id, TodoCompletedRequest req) {
        Todo exist = requireOwned(userId, id);
        exist.setCompleted(req.completed());
        todoMapper.updateById(exist);
        return todoMapper.selectById(id);
    }

    public void delete(Long userId, Long id) {
        Todo exist = requireOwned(userId, id);
        todoMapper.deleteById(exist.getId());
    }

    private Todo requireOwned(Long userId, Long id) {
        Todo todo = todoMapper.selectById(id);
        if (todo == null || !userId.equals(todo.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "todo " + id + " not found");
        }
        return todo;
    }
}