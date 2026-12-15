package com.studia.aplikacja_trenerska.workout.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.studia.aplikacja_trenerska.workout.dto.AssessmentGoal;
import com.studia.aplikacja_trenerska.workout.dto.PlanAssessmentResponse;
import com.studia.aplikacja_trenerska.workout.service.PlanAssessmentService;

@RestController
@RequestMapping("/api/plans")
@PreAuthorize("hasAnyRole('USER', 'TRAINER', 'ADMIN')")
public class PlanAssessmentController {
    private final PlanAssessmentService assessment;

    public PlanAssessmentController(PlanAssessmentService assessment) { this.assessment = assessment; }

    @GetMapping("/{id}/assessment")
    public PlanAssessmentResponse assess(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id,
            @RequestParam(defaultValue = "GENERAL_FITNESS") AssessmentGoal goal) {
        return assessment.assess(principal.getUsername(), id, goal);
    }
}
