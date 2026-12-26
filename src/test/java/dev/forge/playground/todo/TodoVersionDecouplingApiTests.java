package dev.forge.playground.todo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class TodoVersionDecouplingApiTests {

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
    void ac1_postTodoCreatesTodoAndReturns201() throws Exception {
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("Buy milk"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void ac2_getTodoReturns200WithETagHeader() throws Exception {
        MvcResult postResult = mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk"))))
                .andExpect(status().isCreated())
                .andReturn();

        long id = ((Number) JsonPath.read(postResult.getResponse().getContentAsString(), "$.id")).longValue();

        mvc.perform(get("/todos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Buy milk"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(header().exists("ETag"));
    }

    @Test
    void ac3_patchTodoWithIfMatchETagReturns200AndUpdatedETag() throws Exception {
        MvcResult postResult = mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk"))))
                .andExpect(status().isCreated())
                .andReturn();

        long id = ((Number) JsonPath.read(postResult.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult getResult = mvc.perform(get("/todos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();

        String etag = getResult.getResponse().getHeader("ETag");

        MvcResult patchResult = mvc.perform(patch("/todos/{id}", id)
                        .header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy oat milk"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Buy oat milk"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(header().exists("ETag"))
                .andReturn();

        String updatedEtag = patchResult.getResponse().getHeader("ETag");
        assertThat(updatedEtag).isNotEqualTo(etag);
    }

    @Test
    void ac4_patchTodoWithStaleIfMatchReturns412PreconditionFailed() throws Exception {
        MvcResult postResult = mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy milk"))))
                .andExpect(status().isCreated())
                .andReturn();

        long id = ((Number) JsonPath.read(postResult.getResponse().getContentAsString(), "$.id")).longValue();

        MvcResult getResult = mvc.perform(get("/todos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(header().exists("ETag"))
                .andReturn();

        String etag = getResult.getResponse().getHeader("ETag");
        String staleEtag = etag != null ? etag + "_stale" : "\"999\"";

        mvc.perform(patch("/todos/{id}", id)
                        .header("If-Match", staleEtag)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Buy oat milk"))))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.title").value("Precondition Failed"))
                .andExpect(jsonPath("$.instance").value("/todos/" + id));
    }
}
