package com.dumfishing.todolist.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dumfishing.todolist.entity.Todo;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TodoMapper extends BaseMapper<Todo> {
}