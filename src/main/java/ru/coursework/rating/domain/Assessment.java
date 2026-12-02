package ru.coursework.rating.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Assessment {
    private Assessment() {}

    public enum Level {
        NONE("Отсутствует"), MILD("Слабая"), STRONG("Выраженная");
        private final String label;
        Level(String label) { this.label = label; }
        public String label() { return label; }
    }

    public enum Verdict {
        MATCH("Соответствует модели"),
        ABOVE_TARGET("Превышает целевой рейтинг"),
        REVIEW("Требуется ручная проверка");

        private final String label;
        Verdict(String label) { this.label = label; }
        public String label() { return label; }
    }

    public record Request(String game, String build, String profile, String target,
                          Map<Descriptor, Level> content, Boolean chat, Boolean purchases) {
        public Request validated() {
            if (content == null || content.size() != Descriptor.values().length
                    || content.values().stream().anyMatch(java.util.Objects::isNull)
                    || chat == null || purchases == null) {
                throw new IllegalArgumentException("Укажите все признаки контента, чат и покупки.");
            }
            return new Request(requireText(game, "название игры", 120), requireText(build, "версию сборки", 40),
                    requireText(profile, "профиль", 32), requireText(target, "целевой рейтинг", 16),
                    Map.copyOf(content), chat, purchases);
        }

        private static String requireText(String value, String label, int limit) {
            if (value == null || value.isBlank() || value.strip().length() > limit
                    || value.codePoints().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("Проверьте поле «" + label + "» (до " + limit + " символов).");
            }
            return value.strip();
        }
    }

    public record Grade(int rank, String label) {}
    public record Profile(String code, int version, String name, String region, String source,
                          List<Grade> grades, Map<Descriptor, Map<Level, Integer>> rules) {}
    public record Finding(Descriptor descriptor, Level level, Grade minimum, boolean exceedsTarget) {}
    public record Result(UUID id, Instant createdAt, Request input, int policyVersion, String platform,
                         String region, String source, Grade minimum, Verdict verdict,
                         List<Finding> findings, List<String> reviewReasons) {}
    public record Summary(UUID id, Instant createdAt, String game, String build, String platform,
                          String target, String minimum, Verdict verdict) {}
}
