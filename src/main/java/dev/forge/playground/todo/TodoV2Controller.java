package dev.forge.playground.todo;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import org.springframework.data.domain.Page;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/todos")
public class TodoV2Controller {

    private final TodoService service;

    public TodoV2Controller(TodoService service) {
        this.service = service;
    }

    @GetMapping
    public PagedTodoResponse list(
            @RequestParam(name = "q", required = false) @Size(max = 200) String q,
            @RequestParam(name = "done", required = false) Boolean done,
            @RequestParam(name = "sort", required = false) @Pattern(regexp = "^(priority|title)$") String sort,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) int size) {

        Page<Todo> todoPage = service.findPaged(page, size, q, done, sort);
        List<TodoResponse> items = todoPage.getContent().stream()
                .map(TodoResponse::from)
                .toList();
        return new PagedTodoResponse(
                todoPage.getNumber(),
                todoPage.getSize(),
                todoPage.getTotalElements(),
                todoPage.getTotalPages(),
                items
        );
    }

    @GetMapping("/count")
    public TodoCountResponse count(
            @RequestParam(name = "q", required = false) @Size(max = 200) String q,
            @RequestParam(name = "done", required = false) Boolean done) {
        return new TodoCountResponse(service.count(q, done));
    }
}
