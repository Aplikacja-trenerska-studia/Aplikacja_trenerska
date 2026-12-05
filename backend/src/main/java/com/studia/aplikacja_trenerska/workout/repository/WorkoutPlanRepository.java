package com.studia.aplikacja_trenerska.workout.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.studia.aplikacja_trenerska.workout.entity.WorkoutPlan;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, Long> {
    List<WorkoutPlan> findAllByOwnerIdOrderByCreatedAtDescIdDesc(Long ownerId);

    Optional<WorkoutPlan> findByIdAndOwnerId(Long id, Long ownerId);

    Optional<WorkoutPlan> findByShareTokenAndSharedTrue(String shareToken);

    @Query("select p.owner.id from WorkoutPlan p where p.shareToken = :token and p.shared = true")
    Optional<Long> findSharedOwnerIdByShareToken(@Param("token") String token);

    boolean existsByShareToken(String shareToken);
}
