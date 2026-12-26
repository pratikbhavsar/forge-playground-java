package dev.forge.playground.todo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class TodoPatchApiTests {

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
    void ac1_patchTodoDoneWithMatchingIfMatchHeader() throws Exception {
        Todo todo = repository.save(new Todo("A", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String etag = getResult.getResponse().getHeader("ETag");

        MvcResult patchResult = mvc.perform(patch("/todos/{id}", todo.getId())
                        .header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("done", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId()))
                .andExpect(jsonPath("$.title").value("A"))
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(header().exists("ETag"))
                .andReturn();

        String updatedEtag = patchResult.getResponse().getHeader("ETag");
        assertThat(updatedEtag).isNotEqualTo(etag);

        mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("A"))
                .andExpect(jsonPath("$.done").value(true));
    }

    @Test
    void ac2_patchTitleUpdatesTitleAndPreservesDone() throws Exception {
        Todo todo = repository.save(new Todo("A", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String etag = getResult.getResponse().getHeader("ETag");

        mvc.perform(patch("/todos/{id}", todo.getId())
                        .header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "B"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId()))
                .andExpect(jsonPath("$.title").value("B"))
                .andExpect(jsonPath("$.done").value(false));

        mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("B"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void ac3_patchBlankTitleReturns400AndDoesNotModifyTodo() throws Exception {
        Todo todo = repository.save(new Todo("A", false));

        mvc.perform(patch("/todos/{id}", todo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "   "))))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("A"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void ac4_patchNonExistentTodoReturns404() throws Exception {
        mvc.perform(patch("/todos/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("done", true))))
                .andExpect(status().isNotFound());
    }

    @Test
    void ac5_patchWithMismatchedIfMatchReturns412AndDoesNotModify() throws Exception {
        Todo todo = repository.save(new Todo("A", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String staleEtag = getResult.getResponse().getHeader("ETag");

        todo.setTitle("A updated");
        repository.save(todo);

        mvc.perform(patch("/todos/{id}", todo.getId())
                        .header("If-Match", staleEtag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("done", true))))
                .andExpect(status().isPreconditionFailed());

        mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void ac6_patchWithoutIfMatchHeaderSucceedsAndIncrementsETag() throws Exception {
        Todo todo = repository.save(new Todo("A", false));
        MvcResult getResult = mvc.perform(get("/todos/{id}", todo.getId()))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();
        String etag = getResult.getResponse().getHeader("ETag");

        MvcResult patchResult = mvc.perform(patch("/todos/{id}", todo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("done", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(todo.getId()))
                .andExpect(jsonPath("$.title").value("A"))
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(header().exists("ETag"))
                .andReturn();

        String updatedEtag = patchResult.getResponse().getHeader("ETag");
        assertThat(updatedEtag).isNotEqualTo(etag);
    }

    @Test
    void ac7_patchWithInvalidIdTypeReturns400() throws Exception {
        mvc.perform(patch("/todos/invalid-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("done", true))))
                .andExpect(status().isBadRequest());
    }
}
