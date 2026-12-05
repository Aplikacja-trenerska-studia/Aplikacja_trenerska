package com.studia.aplikacja_trenerska;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.studia.aplikacja_trenerska.user.entity.User;
import com.studia.aplikacja_trenerska.user.repository.UserRepository;
import com.studia.aplikacja_trenerska.workout.dto.PlanDayRequest;
import com.studia.aplikacja_trenerska.workout.dto.PlanExerciseRequest;
import com.studia.aplikacja_trenerska.workout.dto.WorkoutPlanRequest;
import com.studia.aplikacja_trenerska.workout.dto.WorkoutPlanResponse;
import com.studia.aplikacja_trenerska.workout.entity.WorkoutPlan;
import com.studia.aplikacja_trenerska.workout.mapper.WorkoutPlanMapper;
import com.studia.aplikacja_trenerska.workout.repository.WorkoutPlanRepository;
import com.studia.aplikacja_trenerska.workout.service.PlanSharingService;
import com.studia.aplikacja_trenerska.workout.service.WorkoutPlanService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@ActiveProfiles("test")
@Timeout(30)
class PlanSharingConcurrencyIntegrationTests {
    private static final String OWNER = "owner@sharing-concurrency.example";
    private static final String RECIPIENT = "recipient@sharing-concurrency.example";
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    @Autowired WorkoutPlanRepository plans;
    @Autowired WorkoutPlanMapper mapper;
    @Autowired PlanSharingService sharing;
    @Autowired WorkoutPlanService workouts;
    @Autowired PlatformTransactionManager transactions;
    @Autowired EntityManager entityManager;
    @MockitoBean JavaMailSender mailSender;
    private long ownerId;
    private long recipientId;
    private long exerciseId;
    private long planId;
    private String token;

    @BeforeEach
    void prepare() {
        cleanup();
        exerciseId = jdbc.queryForObject("select min(id) from exercises", Long.class);
        ownerId = user(OWNER);
        recipientId = user(RECIPIENT);
        planId = workouts.create(OWNER, request("Original", 4)).id();
        token = sharing.share(OWNER, planId).shareToken();
    }

    @AfterEach
    void cleanup() { jdbc.update("delete from users"); }

    @Test
    void sourceCannotBeReplacedBetweenReadingDaysAndReadingTheirExercises() throws Exception {
        var daysLoaded = new CountDownLatch(1);
        var finishCopy = new CountDownLatch(1);
        var editAttempted = new CountDownLatch(1);
        var editLockedOwner = new CountDownLatch(1);
        WorkoutPlanRepository intercepted = mock(WorkoutPlanRepository.class, delegatesTo(plans));
        doAnswer(invocation -> {
            Optional<WorkoutPlan> source = plans.findByShareTokenAndSharedTrue(invocation.getArgument(0));
            assertThat(source.orElseThrow().getDays()).hasSize(1);
            // Exercises are still lazy here, reproducing the previously unsafe gap.
            daysLoaded.countDown();
            await(finishCopy);
            return source;
        }).when(intercepted).findByShareTokenAndSharedTrue(anyString());
        PlanSharingService copyingService = new PlanSharingService(intercepted, users, mapper, entityManager);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var copying = executor.submit(() -> transaction().execute(tx -> copyingService.copy(RECIPIENT, token)));
            await(daysLoaded);
            var editing = executor.submit(() -> transaction().executeWithoutResult(tx -> {
                editAttempted.countDown();
                users.findForUpdateById(ownerId).orElseThrow();
                editLockedOwner.countDown();
                workouts.update(OWNER, planId, request("Replacement", 8));
            }));
            await(editAttempted);
            try {
                assertThat(editLockedOwner.await(250, TimeUnit.MILLISECONDS))
                        .as("Source edits must wait until the entire copy snapshot has been read").isFalse();
            } finally { finishCopy.countDown(); }
            WorkoutPlanResponse copy = copying.get(10, TimeUnit.SECONDS);
            editing.get(10, TimeUnit.SECONDS);
            assertThat(copy.name()).isEqualTo("Original");
            assertThat(copy.days()).hasSize(1);
            assertThat(copy.days().get(0).exercises()).hasSize(1);
            assertThat(copy.days().get(0).exercises().get(0).sets()).isEqualTo(4);
            assertThat(workouts.get(RECIPIENT, copy.id()).days().get(0).exercises()).hasSize(1);
            assertThat(workouts.get(OWNER, planId).days().get(0).exercises().get(0).sets()).isEqualTo(8);
        } finally {
            finishCopy.countDown();
            executor.shutdownNow();
        }
    }

    @ParameterizedTest
    @EnumSource(ConcurrentChange.class)
    void sourceAndAccountStateAreRecheckedAfterWaitingForOwnerLock(ConcurrentChange change) throws Exception {
        var ownerChanged = new CountDownLatch(1);
        var commitChange = new CountDownLatch(1);
        var copyAttemptedOwnerLock = new CountDownLatch(1);
        UserRepository intercepted = mock(UserRepository.class, delegatesTo(users));
        doAnswer(invocation -> {
            Long id = invocation.getArgument(0);
            if (id.equals(ownerId)) copyAttemptedOwnerLock.countDown();
            return users.findForUpdateById(id);
        }).when(intercepted).findForUpdateById(any(Long.class));
        PlanSharingService copyingService = new PlanSharingService(plans, intercepted, mapper, entityManager);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var changing = executor.submit(() -> transaction().executeWithoutResult(tx -> {
                User owner = users.findForUpdateById(ownerId).orElseThrow();
                switch (change) {
                    case EDIT -> workouts.update(OWNER, planId, request("Replacement", 8));
                    case UNSHARE -> sharing.unshare(OWNER, planId);
                    case BLOCK_OWNER -> { owner.setBlocked(true); users.saveAndFlush(owner); }
                    case DISABLE_OWNER -> { owner.setEnabled(false); users.saveAndFlush(owner); }
                    case BLOCK_RECIPIENT, DISABLE_RECIPIENT -> {
                        User recipient = users.findForUpdateById(recipientId).orElseThrow();
                        if (change == ConcurrentChange.BLOCK_RECIPIENT) recipient.setBlocked(true);
                        else recipient.setEnabled(false);
                        users.saveAndFlush(recipient);
                    }
                }
                ownerChanged.countDown();
                await(commitChange);
            }));
            await(ownerChanged);
            var copying = executor.submit(() -> transaction().execute(tx -> copyingService.copy(RECIPIENT, token)));
            try { await(copyAttemptedOwnerLock); }
            finally { commitChange.countDown(); }
            changing.get(10, TimeUnit.SECONDS);
            if (change == ConcurrentChange.EDIT) {
                WorkoutPlanResponse copy = copying.get(10, TimeUnit.SECONDS);
                assertThat(copy.name()).isEqualTo("Replacement");
                assertThat(copy.days().get(0).exercises()).hasSize(1);
                assertThat(copy.days().get(0).exercises().get(0).sets()).isEqualTo(8);
            } else {
                Throwable failure = catchThrowable(() -> copying.get(10, TimeUnit.SECONDS));
                assertThat(failure).isInstanceOf(ExecutionException.class);
                assertThat(failure.getCause()).isInstanceOf(ResponseStatusException.class);
                int expected = change == ConcurrentChange.BLOCK_RECIPIENT
                        || change == ConcurrentChange.DISABLE_RECIPIENT ? 401 : 404;
                assertThat(((ResponseStatusException) failure.getCause()).getStatusCode().value()).isEqualTo(expected);
                assertThat(jdbc.queryForObject("select count(*) from workout_plans where owner_id = ?",
                        Integer.class, recipientId)).isZero();
            }
        } finally {
            commitChange.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void reciprocalCopiesLockBothAccountsInTheSameOrderAndFinish() throws Exception {
        long otherPlanId = workouts.create(RECIPIENT, request("Other", 6)).id();
        String otherToken = sharing.share(RECIPIENT, otherPlanId).shareToken();
        var bothCopiesReady = new CountDownLatch(2);
        var lockOrders = new ConcurrentHashMap<Long, List<Long>>();
        UserRepository intercepted = mock(UserRepository.class, delegatesTo(users));
        doAnswer(invocation -> {
            Long id = invocation.getArgument(0);
            List<Long> order = lockOrders.computeIfAbsent(Thread.currentThread().threadId(), key -> new ArrayList<>());
            if (order.isEmpty()) {
                bothCopiesReady.countDown();
                await(bothCopiesReady);
            }
            order.add(id);
            return users.findForUpdateById(id);
        }).when(intercepted).findForUpdateById(any(Long.class));
        PlanSharingService copyingService = new PlanSharingService(plans, intercepted, mapper, entityManager);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> transaction().execute(tx -> copyingService.copy(RECIPIENT, token)));
            var second = executor.submit(() -> transaction().execute(tx -> copyingService.copy(OWNER, otherToken)));
            assertThat(first.get(10, TimeUnit.SECONDS).name()).isEqualTo("Original");
            assertThat(second.get(10, TimeUnit.SECONDS).name()).isEqualTo("Other");
            assertThat(lockOrders).hasSize(2);
            assertThat(lockOrders.values()).allSatisfy(order -> assertThat(order).containsExactly(ownerId, recipientId));
        } finally {
            bothCopiesReady.countDown();
            bothCopiesReady.countDown();
            executor.shutdownNow();
        }
    }

    private long user(String email) {
        User user = new User();
        user.setEmail(email);
        user.setDisplayName("Sharing concurrency");
        user.setPasswordHash("unused-in-service-tests");
        return users.saveAndFlush(user).getId();
    }

    private WorkoutPlanRequest request(String name, int sets) {
        return new WorkoutPlanRequest(name, "Description", List.of(new PlanDayRequest("Day",
                List.of(new PlanExerciseRequest(exerciseId, sets, 6, BigDecimal.valueOf(60))))));
    }

    private TransactionTemplate transaction() { return new TransactionTemplate(transactions); }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrency latch timed out");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private enum ConcurrentChange { EDIT, UNSHARE, BLOCK_OWNER, DISABLE_OWNER, BLOCK_RECIPIENT, DISABLE_RECIPIENT }
}
