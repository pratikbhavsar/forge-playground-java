package dev.forge.playground.todo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class TodoApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TodoRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
    }

    @Test
    void createsAndFetchesATodo() throws Exception {
        long id = create("Write spec");

        mvc.perform(get("/todos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Write spec"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void listsTodosInCreationOrder() throws Exception {
        create("a");
        create("b");
        create("c");

        mvc.perform(get("/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("a"))
                .andExpect(jsonPath("$[1].title").value("b"))
                .andExpect(jsonPath("$[2].title").value("c"));
    }

    @Test
    void updatesATodo() throws Exception {
        long id = create("Draft");

        mvc.perform(put("/todos/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json("Final", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Final"))
                .andExpect(jsonPath("$.done").value(true));
    }

    @Test
    void deletesATodo() throws Exception {
        long id = create("Temp");

        mvc.perform(delete("/todos/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/todos/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void returns404ForMissingTodo() throws Exception {
        mvc.perform(get("/todos/999")).andExpect(status().isNotFound());
        mvc.perform(put("/todos/999").contentType(MediaType.APPLICATION_JSON).content(json("x", false)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/todos/999")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsBlankTitle() throws Exception {
        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(json("   ", false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void accepts200CharacterTitle() throws Exception {
        String title = "a".repeat(200);
        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(json(title, false)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(title));
    }

    @Test
    void rejects201CharacterTitle() throws Exception {
        String title = "a".repeat(201);
        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(json(title, false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsBodyWithoutTitleField() throws Exception {
        String content = objectMapper.writeValueAsString(Map.of("done", false));
        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(content))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bodyWithoutDoneFieldDefaultsToFalse() throws Exception {
        String content = objectMapper.writeValueAsString(Map.of("title", "Task without done"));
        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(content))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Task without done"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content("{invalid-json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWithNonNumericIdReturns400() throws Exception {
        mvc.perform(get("/todos/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listOnEmptyDatabaseReturns200AndEmptyArray() throws Exception {
        mvc.perform(get("/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    private long create(String title) throws Exception {
        String body = mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(json(title, false)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private String json(String title, boolean done) throws Exception {
        return objectMapper.writeValueAsString(Map.of("title", title, "done", done));
    }
}
