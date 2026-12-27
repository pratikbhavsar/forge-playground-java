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
class TodoV2PrioritySortApiTests {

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
    void ac1_returnsItemsSortedByIdAscendingWhenSortOmitted() throws Exception {
        repository.save(new Todo("Task 1", false, Priority.MEDIUM));
        repository.save(new Todo("Task 2", false, Priority.HIGH));
        repository.save(new Todo("Task 3", false, Priority.LOW));

        mvc.perform(get("/v2/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[1].id").value(2))
                .andExpect(jsonPath("$.items[2].id").value(3));
    }

    @Test
    void ac2_returnsItemsSortedByPriorityWhenRequested() throws Exception {
        repository.save(new Todo("Task 1", false, Priority.MEDIUM));
        repository.save(new Todo("Task 2", false, Priority.HIGH));
        repository.save(new Todo("Task 3", false, Priority.LOW));
        repository.save(new Todo("Task 4", false, Priority.HIGH));

        mvc.perform(get("/v2/todos").param("sort", "priority"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(4)))
                .andExpect(jsonPath("$.items[0].id").value(2))
                .andExpect(jsonPath("$.items[1].id").value(4))
                .andExpect(jsonPath("$.items[2].id").value(1))
                .andExpect(jsonPath("$.items[3].id").value(3));
    }

    @Test
    void ac3_returnsFilteredItemsSortedByPriority() throws Exception {
        repository.save(new Todo("Buy milk", false, Priority.HIGH));
        repository.save(new Todo("Buy bread", false, Priority.LOW));
        repository.save(new Todo("Sell car", false, Priority.HIGH));
        repository.save(new Todo("Buy eggs", false, Priority.MEDIUM));

        mvc.perform(get("/v2/todos").param("q", "Buy").param("sort", "priority"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[1].id").value(4))
                .andExpect(jsonPath("$.items[2].id").value(2));
    }

    @Test
    void ac4_returns400ProblemDetailForInvalidSortValue() throws Exception {
        repository.save(new Todo("Task 1", false, Priority.MEDIUM));

        mvc.perform(get("/v2/todos").param("sort", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void ac5_returns400ProblemDetailForSortDirectionModifier() throws Exception {
        repository.save(new Todo("Task 1", false, Priority.MEDIUM));

        mvc.perform(get("/v2/todos").param("sort", "priority,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400));
    }
}
