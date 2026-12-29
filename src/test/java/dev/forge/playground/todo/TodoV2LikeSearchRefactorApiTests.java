package dev.forge.playground.todo;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TodoV2LikeSearchRefactorApiTests {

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
    void ac1_listSearchLiteralPercentSign() throws Exception {
        repository.save(new Todo("100% complete", false));
        repository.save(new Todo("100 items", false));

        mvc.perform(get("/v2/todos").param("q", "100%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("100% complete"));
    }

    @Test
    void ac2_countSearchLiteralPercentSign() throws Exception {
        repository.save(new Todo("100% complete", false));
        repository.save(new Todo("100 items", false));

        mvc.perform(get("/v2/todos/count").param("q", "100%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void ac3_listSearchLiteralUnderscore() throws Exception {
        repository.save(new Todo("item_1", false));
        repository.save(new Todo("item1", false));

        mvc.perform(get("/v2/todos").param("q", "item_1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("item_1"));
    }

    @Test
    void ac4_countSearchLiteralBackslash() throws Exception {
        repository.save(new Todo("path\\file", false));
        repository.save(new Todo("pathfile", false));

        mvc.perform(get("/v2/todos/count").param("q", "path\\file"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
    }
}
