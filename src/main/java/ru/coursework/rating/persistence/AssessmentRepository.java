package ru.coursework.rating.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import ru.coursework.rating.domain.Descriptor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ru.coursework.rating.domain.Assessment.*;

@Repository
public class AssessmentRepository {
    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public AssessmentRepository(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    private record PolicyRow(String code, int version, String platform, String region, String source) {}
    private record RuleRow(Descriptor descriptor, Level intensity, int rank) {}

    public List<Profile> profiles() {
        return jdbc.sql("""
                SELECT p.code, p.version, p.platform, p.region, p.source
                FROM policy p
                WHERE p.version = (SELECT MAX(n.version) FROM policy n WHERE n.code = p.code)
                ORDER BY p.code
                """).query(PolicyRow.class).list().stream().map(this::loadProfile).toList();
    }

    public Optional<Profile> profile(String code) {
        return jdbc.sql("""
                SELECT code, version, platform, region, source FROM policy
                WHERE code = :code ORDER BY version DESC FETCH FIRST ROW ONLY
                """).param("code", code).query(PolicyRow.class).optional().map(this::loadProfile);
    }

    private Profile loadProfile(PolicyRow policy) {
        List<Grade> grades = jdbc.sql("""
                SELECT position AS rank, label FROM grade WHERE code = ? AND version = ? ORDER BY position
                """).params(policy.code(), policy.version()).query(Grade.class).list();
        if (grades.isEmpty()) {
            throw new IllegalStateException("Отсутствует шкала профиля " + policy.code());
        }
        for (int position = 0; position < grades.size(); position++) {
            if (grades.get(position).rank() != position) {
                throw new IllegalStateException("Непоследовательная шкала профиля " + policy.code());
            }
        }
        var rules = new EnumMap<Descriptor, Map<Level, Integer>>(Descriptor.class);
        jdbc.sql("""
                SELECT descriptor, intensity, grade_position AS rank FROM rating_rule WHERE code = ? AND version = ?
                """).params(policy.code(), policy.version()).query(RuleRow.class).list().forEach(rule ->
                rules.computeIfAbsent(rule.descriptor(), ignored -> new EnumMap<>(Level.class))
                        .put(rule.intensity(), rule.rank()));
        for (Descriptor descriptor : Descriptor.values()) {
            var levels = rules.getOrDefault(descriptor, Map.of());
            if (!levels.containsKey(Level.MILD) || !levels.containsKey(Level.STRONG)
                    || levels.get(Level.MILD) > levels.get(Level.STRONG)) {
                throw new IllegalStateException("Неполный или противоречивый набор правил " + policy.code());
            }
            rules.put(descriptor, Map.copyOf(levels));
        }
        return new Profile(policy.code(), policy.version(), policy.platform(), policy.region(), policy.source(),
                List.copyOf(grades), Map.copyOf(rules));
    }

    public void insert(Result result) {
        String snapshot;
        try {
            snapshot = json.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось сериализовать результат.", e);
        }
        Request input = result.input();
        jdbc.sql("""
                INSERT INTO assessment
                    (id, created_at, profile, policy_version, game, build, target, minimum, verdict, snapshot)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """).params(result.id(), result.createdAt().atOffset(ZoneOffset.UTC), input.profile(),
                result.policyVersion(), input.game(), input.build(), input.target(), result.minimum().label(),
                result.verdict().name(), snapshot).update();
    }

    public Optional<Result> find(UUID id) {
        return jdbc.sql("SELECT snapshot FROM assessment WHERE id = ?").param(id).query(String.class)
                .optional().map(snapshot -> {
                    try {
                        return json.readValue(snapshot, Result.class);
                    } catch (JsonProcessingException e) {
                        throw new IllegalStateException("Не удалось прочитать результат проверки.", e);
                    }
                });
    }

    public List<Summary> recent(int limit) {
        return jdbc.sql("""
                SELECT a.id, a.created_at, a.game, a.build, p.platform, a.target, a.minimum, a.verdict
                FROM assessment a JOIN policy p ON p.code = a.profile AND p.version = a.policy_version
                ORDER BY a.created_at DESC, a.id DESC FETCH FIRST ? ROWS ONLY
                """).param(limit).query((row, number) -> new Summary(row.getObject("id", UUID.class),
                row.getObject("created_at", OffsetDateTime.class).toInstant(),
                row.getString("game"), row.getString("build"), row.getString("platform"),
                row.getString("target"), row.getString("minimum"), Verdict.valueOf(row.getString("verdict")))).list();
    }
}
