package com.dumfishing.todolist;

import com.dumfishing.todolist.dto.TodoCreateRequest;
import com.dumfishing.todolist.entity.Todo;
import com.dumfishing.todolist.mapper.TodoMapper;
import com.dumfishing.todolist.service.TodoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 单元测试：不启动 Spring、不连数据库，用 Mockito 造出"数据库故障"。
 * 目的：证明数据库操作失败时异常会向上抛出，接口不会伪造成功。
 */
@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoMapper todoMapper;

    @InjectMocks
    private TodoService todoService;

    @Test
    @DisplayName("数据库异常时向上抛出，不返回伪造的成功结果")
    void dbFailureIsNotSwallowed() {
        when(todoMapper.insert(any(Todo.class)))
                .thenThrow(new DataAccessException("db down") { });

        assertThrows(DataAccessException.class,
                () -> todoService.create(1L, new TodoCreateRequest("t", null)));
    }
}
