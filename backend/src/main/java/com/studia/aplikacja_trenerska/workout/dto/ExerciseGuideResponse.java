package com.studia.aplikacja_trenerska.workout.dto;

import java.util.List;

import com.studia.aplikacja_trenerska.workout.entity.MovementPattern;

public record ExerciseGuideResponse(String key, MovementPattern movementPattern, boolean compound,
        List<String> equipment, List<String> instructions, List<String> tips) {
    public ExerciseGuideResponse {
        equipment = List.copyOf(equipment);
        instructions = List.copyOf(instructions);
        tips = List.copyOf(tips);
    }
}
