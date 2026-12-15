package com.studia.aplikacja_trenerska.workout.dto;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import com.studia.aplikacja_trenerska.workout.entity.MuscleGroup;

public record PlanAssessmentResponse(String algorithmVersion, AssessmentGoal goal, String scope, int score,
        int maxScore, String summary, List<String> assumptions, Totals totals, List<Component> components,
        List<GroupLoad> muscleGroups, List<DayLoad> days, MovementBalance movementBalance, List<Finding> findings) {

    public record Totals(int days, int exerciseEntries, int distinctExercises, long sets, BigInteger reps,
            BigDecimal externalLoadVolume) { }

    public record Component(String code, String title, int score, int maxScore, String explanation) { }

    public record GroupLoad(MuscleGroup muscleGroup, long sets, int days, int exerciseEntries) { }

    public record DayLoad(Long dayId, int dayIndex, String name, int exerciseEntries, long sets, BigInteger reps,
            BigDecimal externalLoadVolume) { }

    public record MovementBalance(long pushSets, long pullSets, long otherSets, long unknownSets) { }

    public enum Severity { INFO, SUGGESTION, WARNING }

    public record Finding(String code, Severity severity, String title, String description, String observed,
            String target, Long dayId, List<Long> exerciseIds, List<ExerciseResponse> suggestedExercises) { }
}
