package com.studia.aplikacja_trenerska;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.studia.aplikacja_trenerska.auth.service.JwtService;
import com.studia.aplikacja_trenerska.user.entity.User;
import com.studia.aplikacja_trenerska.user.entity.UserRole;
import com.studia.aplikacja_trenerska.user.repository.UserRepository;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.DeserializationFeature;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlanAssessmentApiIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @MockitoBean JavaMailSender mailSender;

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void assessesSavedCycleForEveryOwnerRoleDeterministicallyWithoutWriting(UserRole role) throws Exception {
        String token = token("owner-" + role + "@assessment.example", role);
        List<String> names = List.of("Pompki klasyczne", "Wiosłowanie gumą w siadzie", "Unoszenie ramion bokiem z butelkami",
                "Uginanie ramion z butelkami", "Przysiad z masą ciała", "Most biodrowy", "Dead bug");
        String entries = names.stream().map(name -> entry(exercise(name), 3, 10, "0")).collect(java.util.stream.Collectors.joining(","));
        long plan = plan(token, entries);
        long rows = jdbc.queryForObject("select count(*) from plan_exercises", Long.class);
        var first = mvc.perform(auth(get("/api/plans/{id}/assessment", plan), token))
                .andExpect(status().isOk()).andExpect(jsonPath("algorithmVersion").value("1.0"))
                .andExpect(jsonPath("goal").value("GENERAL_FITNESS")).andExpect(jsonPath("scope").value("PLAN_CYCLE"))
                .andExpect(jsonPath("score").value(100)).andExpect(jsonPath("maxScore").value(100))
                .andExpect(jsonPath("components", hasSize(4))).andExpect(jsonPath("totals.days").value(1))
                .andExpect(jsonPath("totals.exerciseEntries").value(7)).andExpect(jsonPath("totals.sets").value(21))
                .andExpect(jsonPath("totals.reps").value(210)).andExpect(jsonPath("totals.externalLoadVolume").value(0))
                .andExpect(jsonPath("movementBalance.pushSets").value(3)).andExpect(jsonPath("movementBalance.pullSets").value(3))
                .andExpect(jsonPath("movementBalance.otherSets").value(15)).andExpect(jsonPath("movementBalance.unknownSets").value(0))
                .andExpect(jsonPath("muscleGroups", hasSize(12))).andReturn().getResponse().getContentAsString();
        String second = mvc.perform(auth(get("/api/plans/{id}/assessment", plan), token)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(second).isEqualTo(first);
        assertThat(jdbc.queryForObject("select count(*) from plan_exercises", Long.class)).isEqualTo(rows);
    }

    @Test
    void enforcesSessionOwnershipAndGoalEnumWithoutDisclosingForeignPlans() throws Exception {
        String owner = token("owner@assessment.example", UserRole.USER);
        long plan = plan(owner, entry(exercise("Pompki klasyczne"), 3, 10, "0"));
        mvc.perform(get("/api/plans/{id}/assessment", plan)).andExpect(status().isUnauthorized());
        for (UserRole role : UserRole.values()) {
            String other = token("foreign-" + role + "@assessment.example", role);
            String foreign = mvc.perform(auth(get("/api/plans/{id}/assessment", plan), other)).andExpect(status().isNotFound())
                    .andReturn().getResponse().getContentAsString();
            String missing = mvc.perform(auth(get("/api/plans/{id}/assessment", Long.MAX_VALUE), other)).andExpect(status().isNotFound())
                    .andReturn().getResponse().getContentAsString();
            assertThat(foreign).isEqualTo(missing);
        }
        mvc.perform(auth(get("/api/plans/{id}/assessment", plan).param("goal", "unknown"), owner))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("errors.goal").isString());
    }

    @Test
    void missingAreasAndPushPullFindingsOfferOnlyRealReviewedCatalogExercises() throws Exception {
        String owner = token("suggestions@assessment.example", UserRole.USER);
        long plan = plan(owner, entry(exercise("Pompki klasyczne"), 3, 10, "0"));
        String result = mvc.perform(auth(get("/api/plans/{id}/assessment", plan), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.findings[?(@.code == 'MISSING_AREA_BACK')].severity").value(contains("SUGGESTION")))
                .andExpect(jsonPath("$.findings[?(@.code == 'PUSH_PULL_IMBALANCE')].severity").value(contains("SUGGESTION")))
                .andReturn().getResponse().getContentAsString();
        List<Number> suggestions = JsonPath.read(result, "$.findings[*].suggestedExercises[*].id");
        assertThat(suggestions).isNotEmpty();
        for (Number id : suggestions) {
            mvc.perform(auth(get("/api/exercises/{id}", id.longValue()), owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("guide.key").isString());
        }
    }

    @Test
    void unknownGuideAndFullBodyStayExplicitAndNeverInventMovementOrAllMuscleCoverage() throws Exception {
        String owner = token("metadata@assessment.example", UserRole.USER);
        jdbc.update("insert into exercises (name, muscle_group, type) values ('Pompki klasyczne', 'CORE', 'HOME')");
        long custom = jdbc.queryForObject("select id from exercises where name = 'Pompki klasyczne' and muscle_group = 'CORE'", Long.class);
        long plan = plan(owner, entry(custom, 3, 10, "0") + "," + entry(exercise("Burpee bez pompki"), 3, 10, "0"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", plan), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("movementBalance.pushSets").value(0)).andExpect(jsonPath("movementBalance.pullSets").value(0))
                .andExpect(jsonPath("movementBalance.unknownSets").value(3)).andExpect(jsonPath("movementBalance.otherSets").value(3))
                .andExpect(jsonPath("$.components[?(@.code == 'COVERAGE')].score").value(contains(5)))
                .andExpect(jsonPath("$.components[?(@.code == 'PUSH_PULL')].score").value(contains(25)))
                .andExpect(jsonPath("$.findings[?(@.code == 'UNKNOWN_MOVEMENT_METADATA')].exerciseIds[0]").value(contains((int) custom)))
                .andExpect(jsonPath("$.findings[?(@.code == 'FULL_BODY_COUNTED_SEPARATELY')].severity").value(contains("INFO")))
                .andExpect(jsonPath("$.findings[?(@.code == 'NO_COMPARABLE_PUSH_PULL')].severity").value(contains("INFO")));
    }

    @Test
    void goalsChangeOnlyComparisonAndHypertrophyProfileAcceptsBroadRepetitionRanges() throws Exception {
        String owner = token("goals@assessment.example", UserRole.USER);
        long plan = plan(owner, entry(exercise("Pompki klasyczne"), 3, 30, "0"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", plan).param("goal", "HYPERTROPHY"), owner))
                .andExpect(status().isOk()).andExpect(jsonPath("goal").value("HYPERTROPHY"))
                .andExpect(jsonPath("$.components[?(@.code == 'PRESCRIPTION')].score").value(contains(25)));
        mvc.perform(auth(get("/api/plans/{id}/assessment", plan).param("goal", "STRENGTH"), owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.components[?(@.code == 'PRESCRIPTION')].score").value(contains(13)))
                .andExpect(jsonPath("$.findings[?(@.code == 'GOAL_REPS_OUTSIDE_RANGE')].target").value(contains("Wielostawowe ze znanym poradnikiem: 1–6; izolacje i brak poradnika: 6–20 powtórzeń na serię")));
        mvc.perform(auth(get("/api/plans/{id}", plan), owner)).andExpect(jsonPath("days[0].exercises[0].reps").value(30));
    }

    @Test
    void strengthAllowsAccessoryAndUnknownGuideRepetitionsAndSuggestsPriorityOrderWithoutPenalty() throws Exception {
        String owner = token("accessory@assessment.example", UserRole.USER);
        long curl = exercise("Uginanie ramion z butelkami"), raise = exercise("Unoszenie ramion bokiem z butelkami"), push = exercise("Pompki klasyczne");
        String isolations = entry(curl, 3, 12, "0") + "," + entry(raise, 3, 15, "0");
        long late = plan(owner, isolations + "," + entry(push, 3, 5, "0"));
        String lateJson = mvc.perform(auth(get("/api/plans/{id}/assessment", late).param("goal", "STRENGTH"), owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.components[?(@.code == 'PRESCRIPTION')].score").value(contains(25)))
                .andExpect(jsonPath("$.findings[?(@.code == 'GOAL_REPS_OUTSIDE_RANGE')]", hasSize(0)))
                .andExpect(jsonPath("$.findings[?(@.code == 'STRENGTH_PRIORITY_ORDER')].exerciseIds[0]").value(contains((int) push)))
                .andReturn().getResponse().getContentAsString();
        long early = plan(owner, entry(push, 3, 5, "0") + "," + isolations);
        String earlyJson = mvc.perform(auth(get("/api/plans/{id}/assessment", early).param("goal", "STRENGTH"), owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.findings[?(@.code == 'STRENGTH_PRIORITY_ORDER')]", hasSize(0)))
                .andReturn().getResponse().getContentAsString();
        assertThat((Number) JsonPath.read(lateJson, "$.score")).isEqualTo((Number) JsonPath.read(earlyJson, "$.score"));
        jdbc.update("insert into exercises (name, muscle_group, type) values ('Custom accessory', 'CORE', 'HOME')");
        long custom = exercise("Custom accessory");
        long unknown = plan(owner, entry(custom, 3, 12, "0"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", unknown).param("goal", "STRENGTH"), owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.components[?(@.code == 'PRESCRIPTION')].score").value(contains(25)));
    }

    @Test
    void identicalRepetitionAndWeightPrescriptionsSuggestMergingButDifferentWarmupValuesDoNot() throws Exception {
        String owner = token("duplicate@assessment.example", UserRole.USER);
        long push = exercise("Pompki klasyczne");
        long duplicate = plan(owner, entry(push, 2, 10, "0") + "," + entry(push, 3, 10, "0.00"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", duplicate), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("totals.exerciseEntries").value(2)).andExpect(jsonPath("totals.sets").value(5))
                .andExpect(jsonPath("$.findings[?(@.code == 'DUPLICATE_PRESCRIPTION')].severity").value(contains("SUGGESTION")))
                .andExpect(jsonPath("$.components[?(@.code == 'PRESCRIPTION')].score").value(contains(25)))
                .andExpect(jsonPath("$.components[?(@.code == 'RECORDABILITY')].score").value(contains(15)));
        long distinct = plan(owner, entry(push, 2, 10, "0") + "," + entry(push, 3, 5, "0") + "," + entry(push, 3, 10, "1"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", distinct), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.findings[?(@.code == 'DUPLICATE_PRESCRIPTION')]", hasSize(0)));
    }

    @Test
    void combinesRepeatedExerciseSetsAndReportsEveryUnrecordableValue() throws Exception {
        String owner = token("limits@assessment.example", UserRole.USER);
        long push = exercise("Pompki klasyczne");
        long plan = plan(owner, entry(push, 60, 1001, "2000.01") + "," + entry(push, 41, 10, "0"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", plan), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("totals.sets").value(101)).andExpect(jsonPath("totals.distinctExercises").value(1))
                .andExpect(jsonPath("$.components[?(@.code == 'RECORDABILITY')].score").value(contains(0)))
                .andExpect(jsonPath("$.findings[?(@.code == 'LOG_EXERCISE_SETS_EXCEEDED')].exerciseIds[0]").value(contains((int) push)))
                .andExpect(jsonPath("$.findings[?(@.code == 'LOG_REPS_EXCEEDED')].severity").value(contains("WARNING")))
                .andExpect(jsonPath("$.findings[?(@.code == 'LOG_WEIGHT_EXCEEDED')].severity").value(contains("WARNING")));
    }

    @Test
    void exactLogLimitsAreInclusiveButTheWholeDayLimitIsAlsoChecked() throws Exception {
        String owner = token("boundaries@assessment.example", UserRole.USER);
        var ids = jdbc.queryForList("select id from exercises order by id limit 6", Long.class);
        String entries = ids.subList(0, 5).stream().map(id -> entry(id, 100, 1000, "2000"))
                .collect(java.util.stream.Collectors.joining(","));
        long valid = plan(owner, entries);
        mvc.perform(auth(get("/api/plans/{id}/assessment", valid), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("totals.sets").value(500))
                .andExpect(jsonPath("$.components[?(@.code == 'RECORDABILITY')].score").value(contains(15)))
                .andExpect(jsonPath("$.findings[?(@.code == 'LOG_DAY_SETS_EXCEEDED')]", hasSize(0)));
        long excessive = plan(owner, entries + "," + entry(ids.get(5), 1, 1, "0"));
        mvc.perform(auth(get("/api/plans/{id}/assessment", excessive), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("totals.sets").value(501))
                .andExpect(jsonPath("$.components[?(@.code == 'RECORDABILITY')].score").value(contains(0)))
                .andExpect(jsonPath("$.findings[?(@.code == 'LOG_DAY_SETS_EXCEEDED')].observed").value(contains("501")));
    }

    @Test
    void extremeValidPlanUsesLongSetsAndArbitraryPrecisionRepetitionsAndVolume() throws Exception {
        String owner = token("overflow@assessment.example", UserRole.USER);
        String huge = entry(exercise("Pompki klasyczne"), Integer.MAX_VALUE, Integer.MAX_VALUE, "99999.99");
        long plan = plan(owner, huge + "," + huge + "," + huge);
        String json = mvc.perform(auth(get("/api/plans/{id}/assessment", plan), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("totals.sets").value(6442450941L))
                .andReturn().getResponse().getContentAsString();
        var tree = JsonMapper.builder().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build().readTree(json);
        BigInteger expectedReps = BigInteger.valueOf(Integer.MAX_VALUE).pow(2).multiply(BigInteger.valueOf(3));
        assertThat(expectedReps).isGreaterThan(BigInteger.valueOf(Long.MAX_VALUE));
        assertThat(tree.get("totals").get("reps").bigIntegerValue()).isEqualTo(expectedReps);
        assertThat(tree.get("days").get(0).get("reps").bigIntegerValue()).isEqualTo(expectedReps);
        assertThat(tree.get("totals").get("externalLoadVolume").decimalValue())
                .isEqualByComparingTo(new BigDecimal(expectedReps).multiply(new BigDecimal("99999.99")));
        assertThat(tree.get("score").intValue()).isBetween(0, 100);
    }

    private long exercise(String name) {
        return jdbc.queryForObject("select id from exercises where name = ? order by id limit 1", Long.class, name);
    }

    private static String entry(long id, int sets, int reps, String weight) {
        return "{\"exerciseId\":" + id + ",\"sets\":" + sets + ",\"reps\":" + reps + ",\"weight\":" + weight + "}";
    }

    private long plan(String token, String entries) throws Exception {
        String result = mvc.perform(auth(post("/api/plans"), token).content("{\"name\":\"Assessment\",\"days\":[{\"name\":\"Dzień A\",\"exercises\":[" + entries + "]}]}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(result, "$.id")).longValue();
    }

    private String token(String email, UserRole role) {
        User user = new User();
        user.setEmail(email); user.setDisplayName("Assessment test"); user.setPasswordHash("unused"); user.setRole(role);
        return jwt.generateToken(users.saveAndFlush(user));
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }
}
