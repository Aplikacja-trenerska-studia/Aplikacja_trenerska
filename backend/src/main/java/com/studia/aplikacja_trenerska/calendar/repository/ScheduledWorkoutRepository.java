package com.studia.aplikacja_trenerska.calendar.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.studia.aplikacja_trenerska.calendar.entity.ScheduledWorkout;

public interface ScheduledWorkoutRepository extends JpaRepository<ScheduledWorkout, Long> {
    List<ScheduledWorkout> findAllByUserIdAndScheduledDateBetweenOrderByScheduledDateAscIdAsc(
            Long userId, LocalDate from, LocalDate to);

    List<ScheduledWorkout> findAllByUserIdAndScheduledDateBetweenAndCompletedAtIsNullOrderByScheduledDateAscIdAsc(
            Long userId, LocalDate from, LocalDate to);

    Optional<ScheduledWorkout> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndScheduledDate(Long userId, LocalDate scheduledDate);

    @Modifying
    @Query("update ScheduledWorkout s set s.planName = :planName where s.planId = :planId")
    void updatePlanNameSnapshot(@Param("planId") Long planId, @Param("planName") String planName);

    @Modifying
    @Query("update ScheduledWorkout s set s.dayName = :dayName where s.planId = :planId and s.dayIndex = :dayIndex")
    void updateDayNameSnapshot(@Param("planId") Long planId, @Param("dayIndex") int dayIndex,
            @Param("dayName") String dayName);
}
