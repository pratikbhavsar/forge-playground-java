package dev.forge.playground.todo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class TodoOptimisticLockingApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TodoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
        jdbcTemplate.execute("ALTER TABLE todos ALTER COLUMN id RESTART WITH 1");
    }

    @Test
    void ac1_putWithMatchingIfMatchUpdatesAndReturnsETag2() throws Exception {
        Todo todo = repository.save(new Todo("Buy milk", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String etag = getResult.getResponse().getHeader("ETag");

        MvcResult putResult = mvc.perform(put("/todos/{id}", todo.getId())
                        .header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk and eggs", "done", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId()))
                .andExpect(jsonPath("$.title").value("Buy milk and eggs"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(header().exists("ETag"))
                .andReturn();

        String updatedEtag = putResult.getResponse().getHeader("ETag");
        assertThat(updatedEtag).isNotEqualTo(etag);
    }

    @Test
    void ac2_putWithMismatchedIfMatchReturns412AndLeavesDatabaseUnchanged() throws Exception {
        Todo todo = repository.save(new Todo("Buy milk", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String staleEtag = getResult.getResponse().getHeader("ETag");

        todo.setTitle("Buy milk and eggs");
        todo = repository.saveAndFlush(todo);

        mvc.perform(put("/todos/{id}", todo.getId())
                        .header("If-Match", staleEtag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk", "done", false))))
                .andExpect(status().isPreconditionFailed());

        Todo reloaded = repository.findById(todo.getId()).orElseThrow();
        assertEquals("Buy milk and eggs", reloaded.getTitle());
        assertEquals(todo.getVersion(), reloaded.getVersion());
    }

    @Test
    void ac3_getTodoReturns200WithETagHeader() throws Exception {
        Todo todo = repository.save(new Todo("Buy milk", false));

        mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId()))
                .andExpect(jsonPath("$.title").value("Buy milk"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(header().exists("ETag"));
    }

    @Test
    void ac4_putWithoutIfMatchHeaderSucceedsAndReturnsETag2() throws Exception {
        Todo todo = repository.save(new Todo("Buy milk", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String etag = getResult.getResponse().getHeader("ETag");

        MvcResult putResult = mvc.perform(put("/todos/{id}", todo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk and eggs", "done", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId()))
                .andExpect(jsonPath("$.title").value("Buy milk and eggs"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(header().exists("ETag"))
                .andReturn();

        String updatedEtag = putResult.getResponse().getHeader("ETag");
        assertThat(updatedEtag).isNotEqualTo(etag);
    }

    @Test
    void ac5_patchWithMismatchedIfMatchReturns412AndLeavesDatabaseUnchanged() throws Exception {
        Todo todo = repository.save(new Todo("Initial title", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String staleEtag = getResult.getResponse().getHeader("ETag");

        todo.setTitle("Buy milk");
        todo = repository.saveAndFlush(todo);

        mvc.perform(patch("/todos/{id}", todo.getId())
                        .header("If-Match", staleEtag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy eggs"))))
                .andExpect(status().isPreconditionFailed());

        Todo reloaded = repository.findById(todo.getId()).orElseThrow();
        assertEquals("Buy milk", reloaded.getTitle());
        assertEquals(todo.getVersion(), reloaded.getVersion());
    }

    @Test
    void ac6_putNonExistentTodoWithIfMatchReturns404() throws Exception {
        mvc.perform(put("/todos/999")
                        .header("If-Match", "\"1\"")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk", "done", false))))
                .andExpect(status().isNotFound());
    }
}