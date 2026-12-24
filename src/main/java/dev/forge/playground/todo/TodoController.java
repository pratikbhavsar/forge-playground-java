package dev.forge.playground.todo;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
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
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/todos")
public class TodoController {

    private final TodoRepository repository;

    public TodoController(TodoRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<TodoResponse> list() {
        return repository.findAll(Sort.by("id")).stream()
                .map(TodoResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoResponse create(@Valid @RequestBody TodoRequest request) {
        Todo saved = repository.save(new Todo(request.title(), request.done()));
        return TodoResponse.from(saved);
    }

    @GetMapping("/{id}")
    public TodoResponse get(@PathVariable("id") Long id) {
        return TodoResponse.from(findOrThrow(id));
    }

    @PutMapping("/{id}")
    @Transactional
    public TodoResponse update(@PathVariable("id") Long id, @Valid @RequestBody TodoRequest request) {
        Todo todo = findOrThrow(id);
        todo.setTitle(request.title());
        todo.setDone(request.done());
        return TodoResponse.from(repository.save(todo));
    }

    @PatchMapping("/{id}")
    @Transactional
    public ResponseEntity<TodoResponse> patch(
            @PathVariable("id") Long id,
            @RequestHeader(name = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody TodoPatchRequest request) {
        Todo todo = findOrThrow(id);

        if (ifMatch != null && !ifMatch.isBlank()) {
            String cleanIfMatch = ifMatch.replace("\"", "").trim();
            if (!cleanIfMatch.equals(String.valueOf(todo.getVersion()))) {
                throw new ResponseStatusException(HttpStatus.PRECONDITION_FAILED, "Precondition failed");
            }
        }

        if (request.title() != null) {
            todo.setTitle(request.title());
        }
        if (request.done() != null) {
            todo.setDone(request.done());
        }

        Todo updated = repository.saveAndFlush(todo);
        return ResponseEntity.ok()
                .eTag(String.valueOf(updated.getVersion()))
                .body(TodoResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        repository.delete(findOrThrow(id));
    }

    private Todo findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todo not found"));
    }
}
