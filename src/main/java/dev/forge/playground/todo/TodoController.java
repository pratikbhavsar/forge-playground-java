package dev.forge.playground.todo;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/todos")
public class TodoController {

    private final TodoService service;

    public TodoController(TodoService service) {
        this.service = service;
    }

    @GetMapping
    public List<TodoResponse> list() {
        return service.findAll().stream()
                .map(TodoResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoResponse create(@Valid @RequestBody TodoRequest request) {
        Todo saved = service.create(request);
        return TodoResponse.from(saved);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TodoResponse> get(@PathVariable("id") Long id) {
        Todo todo = service.findById(id);
        return ResponseEntity.ok()
                .eTag(String.valueOf(todo.getVersion()))
                .body(TodoResponse.from(todo));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TodoResponse> update(
            @PathVariable("id") Long id,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody TodoRequest request) {
        Todo updated = service.update(id, ifMatch, request);
        return ResponseEntity.ok()
                .eTag(String.valueOf(updated.getVersion()))
                .body(TodoResponse.from(updated));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<TodoResponse> patch(
            @PathVariable("id") Long id,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody TodoPatchRequest request) {
        Todo updated = service.patch(id, ifMatch, request);
        return ResponseEntity.ok()
                .eTag(String.valueOf(updated.getVersion()))
                .body(TodoResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
