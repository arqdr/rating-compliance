package ru.coursework.rating.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.coursework.rating.domain.RatingEngine;
import ru.coursework.rating.persistence.AssessmentRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static ru.coursework.rating.domain.Assessment.*;

@Service
public class AssessmentService {
    private final AssessmentRepository repository;
    private final RatingEngine engine = new RatingEngine();

    public AssessmentService(AssessmentRepository repository) { this.repository = repository; }

    @Transactional
    public Result create(Request request) {
        Request input = request.validated();
        Profile profile = repository.profile(input.profile())
                .orElseThrow(() -> new IllegalArgumentException("Неизвестный профиль платформы."));
        Result result = engine.assess(UUID.randomUUID(), Instant.now(), input, profile);
        repository.insert(result);
        return result;
    }

    public List<Profile> profiles() { return repository.profiles(); }
    public List<Summary> recent() { return repository.recent(50); }
    public Result find(UUID id) { return repository.find(id).orElseThrow(AssessmentMissing::new); }

    public static final class AssessmentMissing extends RuntimeException {}
}
