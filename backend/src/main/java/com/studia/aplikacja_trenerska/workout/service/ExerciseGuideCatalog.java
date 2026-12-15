package com.studia.aplikacja_trenerska.workout.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.studia.aplikacja_trenerska.workout.dto.ExerciseGuideResponse;
import com.studia.aplikacja_trenerska.workout.entity.ExerciseType;
import com.studia.aplikacja_trenerska.workout.entity.MovementPattern;
import com.studia.aplikacja_trenerska.workout.entity.MuscleGroup;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Immutable, shared metadata. Database IDs are deliberately absent from the lookup key. */
@Component
public class ExerciseGuideCatalog {
    private final Map<Identity, Definition> definitions;

    public ExerciseGuideCatalog() {
        Map<Identity, Definition> loaded = new LinkedHashMap<>();
        var keys = new java.util.HashSet<String>();
        try (var input = new ClassPathResource("exercise-guides.json").getInputStream()) {
            JsonNode root = JsonMapper.builder().build().readTree(input);
            if (!root.isArray() || root.isEmpty()) throw new IllegalArgumentException("Guide catalog must be a nonempty array");
            for (JsonNode node : root) {
                String key = requiredText(node, "key");
                if (!key.matches("[a-z0-9]+(?:-[a-z0-9]+)*") || !keys.add(key)) {
                    throw new IllegalArgumentException("Invalid or repeated exercise guide key: " + key);
                }
                String name = requiredText(node, "name");
                MuscleGroup group = MuscleGroup.valueOf(requiredText(node, "muscleGroup"));
                ExerciseType type = ExerciseType.valueOf(requiredText(node, "type"));
                JsonNode compound = node.get("compound");
                if (compound == null || !compound.isBoolean()) throw new IllegalArgumentException("Missing compound flag: " + key);
                var guide = new ExerciseGuideResponse(key, MovementPattern.valueOf(requiredText(node, "movementPattern")),
                        compound.booleanValue(), texts(node, "equipment", -1), texts(node, "instructions", 3), texts(node, "tips", 2));
                var identity = new Identity(name, type, group);
                if (loaded.putIfAbsent(identity, new Definition(name, group, type, guide)) != null) {
                    throw new IllegalArgumentException("Repeated exercise guide identity: " + name);
                }
            }
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot load the bundled exercise guide catalog", ex);
        }
        definitions = java.util.Collections.unmodifiableMap(loaded);
    }

    public Optional<ExerciseGuideResponse> find(String name, ExerciseType type, MuscleGroup muscleGroup) {
        return Optional.ofNullable(definitions.get(new Identity(name, type, muscleGroup))).map(Definition::guide);
    }

    public List<Definition> all() { return List.copyOf(definitions.values()); }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString() || value.stringValue().isBlank()) {
            throw new IllegalArgumentException("Missing guide field: " + field);
        }
        return value.stringValue();
    }

    private static List<String> texts(JsonNode node, String field, int requiredSize) {
        JsonNode values = node.get(field);
        if (values == null || !values.isArray() || (requiredSize >= 0 && values.size() != requiredSize)) {
            throw new IllegalArgumentException("Invalid guide list: " + field);
        }
        List<String> result = new ArrayList<>();
        for (JsonNode value : values) {
            if (!value.isString() || value.stringValue().isBlank()) throw new IllegalArgumentException("Empty guide list item: " + field);
            result.add(value.stringValue());
        }
        return List.copyOf(result);
    }

    public record Definition(String name, MuscleGroup muscleGroup, ExerciseType type, ExerciseGuideResponse guide) { }
    private record Identity(String name, ExerciseType type, MuscleGroup muscleGroup) { }
}
