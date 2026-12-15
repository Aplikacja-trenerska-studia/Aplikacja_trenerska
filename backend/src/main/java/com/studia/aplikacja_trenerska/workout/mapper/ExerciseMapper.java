package com.studia.aplikacja_trenerska.workout.mapper;

import org.springframework.stereotype.Component;

import com.studia.aplikacja_trenerska.workout.dto.ExerciseResponse;
import com.studia.aplikacja_trenerska.workout.entity.Exercise;
import com.studia.aplikacja_trenerska.workout.service.ExerciseGuideCatalog;

@Component
public class ExerciseMapper {
    private final ExerciseGuideCatalog guides;

    public ExerciseMapper(ExerciseGuideCatalog guides) { this.guides = guides; }

    public ExerciseResponse toResponse(Exercise exercise) {
        return new ExerciseResponse(exercise.getId(), exercise.getName(), exercise.getMuscleGroup(),
                exercise.getType(), exercise.getDescription(),
                guides.find(exercise.getName(), exercise.getType(), exercise.getMuscleGroup()).orElse(null));
    }
}
