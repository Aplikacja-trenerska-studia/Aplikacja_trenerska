package com.studia.aplikacja_trenerska.workout.dto;

/** Broad comparison profiles, not individual exercise prescriptions. */
public enum AssessmentGoal {
    GENERAL_FITNESS(1, 4, 6, 20),
    STRENGTH(2, 6, 1, 6),
    HYPERTROPHY(2, 6, 5, 30);

    private final int minSets, maxSets, minReps, maxReps;

    AssessmentGoal(int minSets, int maxSets, int minReps, int maxReps) {
        this.minSets = minSets;
        this.maxSets = maxSets;
        this.minReps = minReps;
        this.maxReps = maxReps;
    }

    public int minSets() { return minSets; }
    public int maxSets() { return maxSets; }
    public int minReps() { return minReps; }
    public int maxReps() { return maxReps; }
}
