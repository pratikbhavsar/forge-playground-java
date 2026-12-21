package dev.forge.playground.todo;

import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/v2/todos")
public class TodoV2Controller {

    private static final int MAX_PAGE_SIZE = 100;

    private final TodoRepository repository;

    public TodoV2Controller(TodoRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public PagedTodoResponse list(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "20") @Min(1) int size) {

        int effectiveSize = Math.min(size, MAX_PAGE_SIZE);
        Page<Todo> todoPage = repository.findAll(PageRequest.of(page, effectiveSize, Sort.by("id")));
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
}
