package dev.forge.playground.todo;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TodoV2DoneFilterApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TodoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
        jdbcTemplate.execute("ALTER TABLE todos ALTER COLUMN id RESTART WITH 1");
    }

    @Test
    void ac1_filterByDoneTrue() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Walk dog", true));
        repository.save(new Todo("Clean room", false));

        mvc.perform(get("/v2/todos").param("done", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Walk dog"))
                .andExpect(jsonPath("$.items[0].done").value(true));
    }

    @Test
    void ac2_filterByDoneFalse() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Walk dog", true));
        repository.save(new Todo("Clean room", false));

        mvc.perform(get("/v2/todos").param("done", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Buy milk"))
                .andExpect(jsonPath("$.items[0].done").value(false))
                .andExpect(jsonPath("$.items[1].title").value("Clean room"))
                .andExpect(jsonPath("$.items[1].done").value(false));
    }

    @Test
    void ac3_withoutDoneParamReturnsAllTodos() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Walk dog", true));
        repository.save(new Todo("Clean room", false));

        mvc.perform(get("/v2/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.items[0].title").value("Buy milk"))
                .andExpect(jsonPath("$.items[1].title").value("Walk dog"))
                .andExpect(jsonPath("$.items[2].title").value("Clean room"));
    }

    @Test
    void ac4_filterBySearchAndDone() throws Exception {
        repository.save(new Todo("Report issue A", false));
        repository.save(new Todo("Fix issue B", true));
        repository.save(new Todo("Update docs", false));
        repository.save(new Todo("Close issue C", false));

        mvc.perform(get("/v2/todos").param("q", "issue").param("done", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Report issue A"))
                .andExpect(jsonPath("$.items[1].title").value("Close issue C"));
    }

    @Test
    void ac5_filterByDoneAndSortByPriority() throws Exception {
        repository.save(new Todo("Low priority task", false, Priority.LOW));
        repository.save(new Todo("High priority finished task", true, Priority.HIGH));
        repository.save(new Todo("High priority task", false, Priority.HIGH));

        mvc.perform(get("/v2/todos").param("done", "false").param("sort", "priority"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("High priority task"))
                .andExpect(jsonPath("$.items[1].title").value("Low priority task"));
    }

    @Test
    void ac6_filterBySearchDoneSortPriorityPage0() throws Exception {
        repository.save(new Todo("Plan project alpha", true, Priority.HIGH));
        repository.save(new Todo("Review task draft", false, Priority.LOW));
        repository.save(new Todo("Submit task report", true, Priority.MEDIUM));
        repository.save(new Todo("Urgent task fix", true, Priority.HIGH));
        repository.save(new Todo("Archive task logs", true, Priority.LOW));

        mvc.perform(get("/v2/todos")
                        .param("q", "task")
                        .param("done", "true")
                        .param("sort", "priority")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Urgent task fix"))
                .andExpect(jsonPath("$.items[1].title").value("Submit task report"));
    }

    @Test
    void ac7_filterBySearchDoneSortPriorityPage1() throws Exception {
        repository.save(new Todo("Plan project alpha", true, Priority.HIGH));
        repository.save(new Todo("Review task draft", false, Priority.LOW));
        repository.save(new Todo("Submit task report", true, Priority.MEDIUM));
        repository.save(new Todo("Urgent task fix", true, Priority.HIGH));
        repository.save(new Todo("Archive task logs", true, Priority.LOW));

        mvc.perform(get("/v2/todos")
                        .param("q", "task")
                        .param("done", "true")
                        .param("sort", "priority")
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Archive task logs"));
    }

    @Test
    void ac8_invalidDoneParamReturnsProblemDetail400() throws Exception {
        mvc.perform(get("/v2/todos").param("done", "maybe"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/v2/todos"));
    }
}
