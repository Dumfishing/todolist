package com.dumfishing.todolist;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TodoFlowTest {

    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper om;

    private MockHttpSession loginNewUser() throws Exception {
        String username = "u" + UUID.randomUUID().toString().substring(0, 8);
        String registerBody = om.writeValueAsString(new java.util.HashMap<String, Object>() {{
            put("username", username);
            put("password", PASSWORD);
            put("nickname", "测试用户");
        }});
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isOk());

        MvcResult result = mvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(new java.util.HashMap<String, Object>() {{
                            put("username", username);
                            put("password", PASSWORD);
                        }})))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session, "登录后应当有 Session");
        return session;
    }

    private long createTodo(MockHttpSession session, String title) throws Exception {
        MvcResult result = mvc.perform(post("/api/todos")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"content\":\"c\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = om.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    @Test
    @DisplayName("注册 → 登录 → 查询当前用户")
    void registerLoginAndMe() throws Exception {
        MockHttpSession session = loginNewUser();
        mvc.perform(get("/api/users/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").isNotEmpty())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("重复注册返回 409")
    void duplicateRegister() throws Exception {
        MockHttpSession session = loginNewUser();
        String username = om.readTree(mvc.perform(get("/api/users/me").session(session))
                .andReturn().getResponse().getContentAsString()).get("username").asText();

        mvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("密码错误返回 401")
    void wrongPassword() throws Exception {
        MockHttpSession session = loginNewUser();
        String username = om.readTree(mvc.perform(get("/api/users/me").session(session))
                .andReturn().getResponse().getContentAsString()).get("username").asText();

        mvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("未登录访问待办返回 401")
    void unauthenticatedReturns401() throws Exception {
        mvc.perform(get("/api/todos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("待办完整增删改查")
    void todoCrud() throws Exception {
        MockHttpSession session = loginNewUser();
        long id = createTodo(session, "buy milk");

        mvc.perform(get("/api/todos").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("buy milk"));

        mvc.perform(get("/api/todos/" + id).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mvc.perform(put("/api/todos/" + id).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"buy milk v2\",\"content\":\"2L\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("buy milk v2"));

        mvc.perform(patch("/api/todos/" + id + "/completed").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));

        mvc.perform(delete("/api/todos/" + id).session(session))
                .andExpect(status().isOk());

        mvc.perform(get("/api/todos/" + id).session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("标题为空返回 400")
    void emptyTitleReturns400() throws Exception {
        MockHttpSession session = loginNewUser();
        mvc.perform(post("/api/todos").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("访问别人的待办返回 404（越权）")
    void crossUserAccessReturns404() throws Exception {
        MockHttpSession alice = loginNewUser();
        long aliceTodoId = createTodo(alice, "alice todo");

        MockHttpSession bob = loginNewUser();
        mvc.perform(get("/api/todos/" + aliceTodoId).session(bob))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/todos/" + aliceTodoId).session(bob))
                .andExpect(status().isNotFound());

        // 原主人仍然能访问，证明数据没被删
        mvc.perform(get("/api/todos/" + aliceTodoId).session(alice))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("修改资料与修改密码")
    void updateProfileAndPassword() throws Exception {
        MockHttpSession session = loginNewUser();

        mvc.perform(put("/api/users/me").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"新昵称\",\"email\":\"a@b.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("新昵称"));

        mvc.perform(put("/api/users/me/password").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"" + PASSWORD + "\",\"newPassword\":\"newpass456\"}"))
                .andExpect(status().isOk());

        // 旧密码登录应当失败
        String username = om.readTree(mvc.perform(get("/api/users/me").session(session))
                .andReturn().getResponse().getContentAsString()).get("username").asText();
        mvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
        // 新密码登录成功
        mvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"newpass456\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("退出后会话被销毁，再用同一会话访问受保护接口被拒")
    void logoutInvalidatesSession() throws Exception {
        MockHttpSession session = loginNewUser();
        assertFalse(session.isInvalid(), "登录后会话应当是有效的");

        // 退出：服务端执行 session.invalidate()
        mvc.perform(post("/api/users/logout").session(session)).andExpect(status().isOk());

        // 关键断言：服务端那个会话对象已经被销毁
        //（浏览器再拿旧 JSESSIONID 过来，就等同"没有会话"，即 401）
        assertTrue(session.isInvalid(), "退出后服务端应销毁会话");

        // 没有会话访问受保护接口 → 401
        mvc.perform(get("/api/todos")).andExpect(status().isUnauthorized());
    }
}

