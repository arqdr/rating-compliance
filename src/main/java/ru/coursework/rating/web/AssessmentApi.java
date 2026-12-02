package ru.coursework.rating.web;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import ru.coursework.rating.service.AssessmentService;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import static ru.coursework.rating.domain.Assessment.*;

@RestController
@RequestMapping("/api")
public class AssessmentApi {
    private final AssessmentService service;

    public AssessmentApi(AssessmentService service) { this.service = service; }

    @GetMapping("/profiles")
    public List<Profile> profiles() { return service.profiles(); }

    @GetMapping("/assessments")
    public List<Summary> history() { return service.recent(); }

    @GetMapping("/assessments/{id}")
    public Result find(@PathVariable UUID id) { return service.find(id); }

    @PostMapping("/assessments")
    public ResponseEntity<Result> create(@RequestBody Request input) {
        Result result = service.create(input);
        return ResponseEntity.created(URI.create("/api/assessments/" + result.id())).body(result);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalid(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Проверьте структуру JSON и значения полей.");
    }

    @ExceptionHandler(AssessmentService.AssessmentMissing.class)
    public ProblemDetail missing() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Проверка с таким идентификатором отсутствует.");
    }
}
