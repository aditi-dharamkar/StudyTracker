package com.example.studytracker.services;

import com.example.studytracker.entity.StudyItem;
import com.example.studytracker.entity.User;
import com.example.studytracker.repository.ReviewHistoryRepository;
import com.example.studytracker.repository.StudyItemRepository;
import com.example.studytracker.repository.UserRepository;
import com.example.studytracker.repository.MistakeEntryRepository;
import com.example.studytracker.repository.DailyActivityRepository;
import com.example.studytracker.entity.DailyActivity;
import com.example.studytracker.dto.ReviewQueueItemDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class StudyItemServiceReviewTests {
	@Mock StudyItemRepository itemRepository;
	@Mock UserRepository userRepository;
	@Mock ReviewHistoryRepository historyRepository;
	@Mock MistakeEntryRepository mistakeRepository;
	@Mock DailyActivityRepository activityRepository;

	private StudyItemService service;
	private User user;
	private Principal principal;

	@BeforeEach
	void setUp() {
		service = new StudyItemService(itemRepository, userRepository, historyRepository, mistakeRepository, activityRepository);
		user = new User();
		user.setEmail("learner@example.com");
		principal = () -> "learner@example.com";
		when(userRepository.findByEmail(principal.getName())).thenReturn(Optional.of(user));
		org.mockito.Mockito.lenient().when(activityRepository.findByUserAndActivityDate(eq(user), any(LocalDate.class))).thenReturn(Optional.empty());
	}

	@Test
	void easyMovesThroughIntervalsAndEasyAtTwentyOneMastered() {
		StudyItem item = solvedItem(12, 1, LocalDate.now(ZoneId.of("Asia/Kolkata")));
		when(itemRepository.findByIdAndUser(eq(12), same(user))).thenReturn(Optional.of(item));
		when(itemRepository.save(any())).thenAnswer(call -> call.getArgument(0));

		service.review(12, "Easy", "line one", null, null, principal);
		assertEquals(3, item.getReviewIntervalDays());
		item.setNextReviewDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
		service.review(12, "Easy", "line one", null, null, principal);
		assertEquals(7, item.getReviewIntervalDays());
		item.setNextReviewDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
		service.review(12, "Easy", "line one", null, null, principal);
		assertEquals(21, item.getReviewIntervalDays());
		item.setNextReviewDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
		service.review(12, "Easy", "line one", null, null, principal);
		assertTrue(item.isMastered());
		assertEquals("Mastered", item.getStatus());
		assertEquals(21, item.getReviewIntervalDays());
		verify(historyRepository, times(4)).save(any());
	}

	@Test
	void hardRepeatsAndForgotRestartsAtOneDay() {
		StudyItem item = solvedItem(13, 7, LocalDate.now(ZoneId.of("Asia/Kolkata")));
		when(itemRepository.findByIdAndUser(eq(13), same(user))).thenReturn(Optional.of(item));
		when(itemRepository.save(any())).thenAnswer(call -> call.getArgument(0));

		service.review(13, "Hard", "line one", null, null, principal);
		assertEquals(7, item.getReviewIntervalDays());
		item.setNextReviewDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
		service.review(13, "Forgot", "line one", null, null, principal);
		assertEquals(1, item.getReviewIntervalDays());
	}

	@Test
	void aUserCannotReviewAnotherUsersItem() {
		when(itemRepository.findByIdAndUser(eq(20), same(user))).thenReturn(Optional.empty());
		assertThrows(java.util.NoSuchElementException.class, () -> service.review(20, "Easy", "line one", null, null, principal));
		verifyNoInteractions(historyRepository);
	}

	@Test
	void reviewRequiresAOneLineApproach() {
		StudyItem item = solvedItem(14, 1, LocalDate.now(ZoneId.of("Asia/Kolkata")));
		when(itemRepository.findByIdAndUser(eq(14), same(user))).thenReturn(Optional.of(item));
		assertThrows(IllegalArgumentException.class,
				() -> service.review(14, "Easy", "first line\nsecond line", null, null, principal));
		verifyNoInteractions(historyRepository);
	}

	@Test
	void existingSolvedItemsWithoutReviewDatesAreDueToday() {
		StudyItem item = solvedItem(21, 0, null);
		when(itemRepository.findByUser(user)).thenReturn(List.of(item));
		when(itemRepository.save(any())).thenAnswer(call -> call.getArgument(0));

		assertEquals(List.of(new ReviewQueueItemDto(21, "LEETCODE", "Example problem", "Solved",
				LocalDate.now(ZoneId.of("Asia/Kolkata")), true, 1)), service.getDueReviews(principal));
		assertEquals(LocalDate.now(ZoneId.of("Asia/Kolkata")), item.getNextReviewDate());
		assertEquals(1, item.getReviewIntervalDays());
	}

	@Test
	void dueQueueIncludesOverduePendingAssignmentsButNotCompletedOnes() {
		LocalDate yesterday = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1);
		StudyItem pending = new StudyItem();
		pending.setId(30);
		pending.setUser(user);
		pending.setType("ASSIGNMENT");
		pending.setTitle("Overdue assignment");
		pending.setStatus("Pending");
		pending.setDueDate(yesterday);
		StudyItem done = new StudyItem();
		done.setId(31);
		done.setUser(user);
		done.setType("ASSIGNMENT");
		done.setTitle("Completed assignment");
		done.setStatus("Done");
		done.setDueDate(yesterday);
		when(itemRepository.findByUser(user)).thenReturn(List.of(pending, done));

		assertEquals(List.of(new ReviewQueueItemDto(30, "ASSIGNMENT", "Overdue assignment", "Pending",
			yesterday, false, null)), service.getDueReviews(principal));
	}

	@Test
	void dashboardCountsOnlyConsecutiveGoalDaysAndKeepsHistoricalGoalSnapshot() {
		LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
		DailyActivity older = activity(today.minusDays(2), 2, 0, 2);
		DailyActivity yesterday = activity(today.minusDays(1), 1, 0, 1);
		when(activityRepository.findByUserAndActivityDateBetweenOrderByActivityDateAsc(
				eq(user), any(LocalDate.class), eq(today))).thenReturn(java.util.List.of(older, yesterday));
		when(mistakeRepository.findByUser(user)).thenReturn(java.util.List.of());

		var dashboard = service.getDashboard(principal);
		assertEquals(2, dashboard.currentStreak());
		assertEquals(2, dashboard.longestStreak());
		assertTrue(dashboard.activity().stream().filter(day -> day.date().equals(today.minusDays(2))).findFirst().orElseThrow().goalMet());

		when(userRepository.save(user)).thenReturn(user);
		service.updateDailyGoal(4, principal);
		assertEquals(2, older.getGoalSnapshot());
		assertEquals(4, user.getDailyGoal());
	}

	private StudyItem solvedItem(int id, int interval, LocalDate dueDate) {
		StudyItem item = new StudyItem();
		item.setId(id);
		item.setUser(user);
		item.setType("LEETCODE");
		item.setTitle("Example problem");
		item.setStatus("Solved");
		item.setReviewIntervalDays(interval);
		item.setNextReviewDate(dueDate);
		return item;
	}

	private DailyActivity activity(LocalDate date, int solves, int reviews, int goal) {
		DailyActivity activity = new DailyActivity();
		activity.setUser(user);
		activity.setActivityDate(date);
		activity.setSolves(solves);
		activity.setReviews(reviews);
		activity.setGoalSnapshot(goal);
		return activity;
	}
}
