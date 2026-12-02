package ru.coursework.rating.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static ru.coursework.rating.domain.Assessment.*;

public final class RatingEngine {
    public Result assess(UUID id, Instant time, Request input, Profile profile) {
        Grade target = profile.grades().stream().filter(grade -> grade.label().equals(input.target()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Рейтинг отсутствует в выбранном профиле."));
        Grade minimum = profile.grades().getFirst();
        List<Finding> findings = new ArrayList<>();
        for (Descriptor descriptor : Descriptor.values()) {
            Level level = input.content().get(descriptor);
            if (level == Level.NONE) {
                continue;
            }
            int rank = profile.rules().get(descriptor).get(level);
            Grade grade = profile.grades().get(rank);
            findings.add(new Finding(descriptor, level, grade, rank > target.rank()));
            if (rank > minimum.rank()) {
                minimum = grade;
            }
        }
        List<String> review = new ArrayList<>();
        if (input.chat()) {
            review.add("Проверьте, как игроки общаются и какие средства модерации предусмотрены.");
        }
        if (input.purchases()) {
            review.add("Уточните характер покупок и наличие платных случайных предметов.");
        }
        Verdict verdict = Verdict.MATCH;
        if (minimum.rank() > target.rank()) {
            verdict = Verdict.ABOVE_TARGET;
        } else if (!review.isEmpty()) {
            verdict = Verdict.REVIEW;
        }
        return new Result(id, time, input, profile.version(), profile.name(), profile.region(), profile.source(),
                minimum, verdict, List.copyOf(findings), List.copyOf(review));
    }
}
