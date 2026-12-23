package com.example.studytracker.services;

import com.example.studytracker.dto.StudyItemDto;
import com.example.studytracker.entity.StudyItem;
import com.example.studytracker.entity.User;
import com.example.studytracker.entity.ReviewHistory;
import com.example.studytracker.entity.MistakeEntry;
import com.example.studytracker.entity.DailyActivity;
import com.example.studytracker.dto.ReviewQueueItemDto;
import com.example.studytracker.dto.ReviewContextDto;
import com.example.studytracker.dto.DashboardDto;
import com.example.studytracker.repository.StudyItemRepository;
import com.example.studytracker.repository.ReviewHistoryRepository;
import com.example.studytracker.repository.MistakeEntryRepository;
import com.example.studytracker.repository.DailyActivityRepository;
import com.example.studytracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.NoSuchElementException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudyItemService {

	private final StudyItemRepository repository;
	private final UserRepository userRepository;
	private final ReviewHistoryRepository reviewHistoryRepository;
	private final MistakeEntryRepository mistakeEntryRepository;
	private final DailyActivityRepository dailyActivityRepository;
	private static final int[] REVIEW_INTERVALS = {1, 3, 7, 21};
	private static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");

	public StudyItemService(StudyItemRepository repository, UserRepository userRepository,
			ReviewHistoryRepository reviewHistoryRepository, MistakeEntryRepository mistakeEntryRepository,
			DailyActivityRepository dailyActivityRepository) {
		this.repository = repository;
		this.userRepository = userRepository;
		this.reviewHistoryRepository = reviewHistoryRepository;
		this.mistakeEntryRepository = mistakeEntryRepository;
		this.dailyActivityRepository = dailyActivityRepository;
	}

	private User getCurrentUser(Principal principal) {
		if (principal == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
		}
		return userRepository.findByEmail(principal.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
	}

	public List<StudyItem> getItems(String type, String search, Principal principal) {
		User user = getCurrentUser(principal);
		boolean hasType = type != null && !type.isBlank();
		boolean hasSearch = search != null && !search.isBlank();

		if (hasType && hasSearch) {
			return repository.findByUserAndTypeAndTitleContainingIgnoreCase(user, type, search.trim());
		}
		if (hasType) {
			return repository.findByUserAndType(user, type);
		}
		if (hasSearch) {
			return repository.findByUserAndTitleContainingIgnoreCase(user, search.trim());
		}
		return repository.findByUser(user);
	}

	@Transactional
	public StudyItem addItem(StudyItemDto dto, Principal principal) {
		User user = getCurrentUser(principal);
		String statusError = checkStatus(dto.getType(), dto.getStatus());
		if (statusError != null) {
			throw new IllegalArgumentException(statusError);
		}
		if ("LEETCODE".equals(dto.getType()) && "Solved".equals(dto.getStatus())) validateApproach(dto.getApproach());
		else if (dto.getApproach() != null && !dto.getApproach().isBlank()) {
			throw new IllegalArgumentException("An approach can only be saved when a LeetCode item is Solved");
		}
		if ("LEETCODE".equals(dto.getType())) validateMistake(dto.getMistakeTag(), dto.getMistakeNote());
		else if ((dto.getMistakeTag() != null && !dto.getMistakeTag().isBlank())
				|| (dto.getMistakeNote() != null && !dto.getMistakeNote().isBlank())) {
			throw new IllegalArgumentException("Mistake tags are only available for LeetCode items");
		}

		// Copy the values from the DTO into a new entity associated with the current user.
		StudyItem item = new StudyItem();
		item.setUser(user);
		item.setType(dto.getType());
		item.setTitle(dto.getTitle());
		item.setDescription(dto.getDescription());
		item.setApproach(dto.getApproach());
		item.setStatus(cleanStatus(dto.getStatus()));
		item.setDueDate(dto.getDueDate());
		if ("LEETCODE".equals(dto.getType()) && "Solved".equals(item.getStatus())) {
			item.setReviewIntervalDays(1);
			item.setNextReviewDate(today().plusDays(1));
		}

		StudyItem saved = repository.save(item);
		if ("LEETCODE".equals(saved.getType()) && "Solved".equals(saved.getStatus())) {
			recordActivity(user, true);
			saveMistake(user, saved, dto.getMistakeTag(), dto.getMistakeNote(), "Solve");
		}
		return saved;
	}

	@Transactional
	public StudyItem markAsDone(Integer id, String approach, String mistakeTag, String mistakeNote, Principal principal) {
		User user = getCurrentUser(principal);
		StudyItem item = repository.findByIdAndUser(id, user)
				.orElseThrow(() -> new NoSuchElementException("No item found with id " + id));

		boolean newlySolved = false;
		boolean newlyCompleted = false;
		// Each type has its own "finished" status.
		if (item.getType().equals("LEETCODE")) {
			newlySolved = !"Solved".equals(item.getStatus()) && !item.isMastered();
			if (newlySolved) validateApproach(approach);
			validateMistake(mistakeTag, mistakeNote);
			item.setStatus("Solved");
			if (newlySolved) item.setApproach(approach.trim());
			if (newlySolved || item.getNextReviewDate() == null) {
				item.setMastered(false);
				item.setReviewIntervalDays(1);
				item.setNextReviewDate(today().plusDays(1));
			}
		} else if (item.getType().equals("ASSIGNMENT")) {
			newlyCompleted = !"Done".equals(item.getStatus());
			item.setStatus("Done");
		} else {
			throw new IllegalArgumentException("NOTE items don't have a status");
		}
		StudyItem saved = repository.save(item);
		if (item.getType().equals("LEETCODE") && newlySolved) {
			recordActivity(user, true);
			saveMistake(user, item, mistakeTag, mistakeNote, "Solve");
		}
		if (newlyCompleted || newlySolved) recordCompletion(user);
		return saved;
	}

	@Transactional
	public List<ReviewQueueItemDto> getDueReviews(Principal principal) {
		User user = getCurrentUser(principal);
		List<StudyItem> allItems = repository.findByUser(user);
		LocalDate today = today();
		for (StudyItem item : allItems) {
			if ("Solved".equals(item.getStatus()) && !item.isMastered() && item.getNextReviewDate() == null) {
				item.setReviewIntervalDays(1);
				item.setNextReviewDate(today);
				repository.save(item);
			}
		}
		return allItems.stream().filter(item -> {
			boolean dueReview = "LEETCODE".equals(item.getType()) && "Solved".equals(item.getStatus())
					&& !item.isMastered() && item.getNextReviewDate() != null && !item.getNextReviewDate().isAfter(today);
			boolean dueTask = !"NOTE".equals(item.getType()) && !isFinished(item)
					&& item.getDueDate() != null && !item.getDueDate().isAfter(today);
			return dueReview || dueTask;
		}).map(item -> {
			boolean reviewDue = "LEETCODE".equals(item.getType()) && "Solved".equals(item.getStatus())
					&& item.getNextReviewDate() != null && !item.getNextReviewDate().isAfter(today);
			LocalDate date = reviewDue ? item.getNextReviewDate() : item.getDueDate();
			return new ReviewQueueItemDto(item.getId(), item.getType(), item.getTitle(), item.getStatus(), date,
					reviewDue, item.getReviewIntervalDays());
		}).sorted(java.util.Comparator.comparing(ReviewQueueItemDto::dueDate)
				.thenComparing(ReviewQueueItemDto::title, String.CASE_INSENSITIVE_ORDER)).toList();
	}

	private boolean isFinished(StudyItem item) {
		return "Solved".equals(item.getStatus()) || "Mastered".equals(item.getStatus()) || "Done".equals(item.getStatus());
	}

	@Transactional
	public StudyItem review(Integer id, String choice, String recalledApproach, String mistakeTag,
			String mistakeNote, Principal principal) {
		User user = getCurrentUser(principal);
		StudyItem item = repository.findByIdAndUser(id, user)
				.orElseThrow(() -> new NoSuchElementException("No item found with id " + id));
		if (!"LEETCODE".equals(item.getType()) || !"Solved".equals(item.getStatus()) || item.isMastered()) {
			throw new IllegalArgumentException("Only active solved LeetCode items can be reviewed");
		}
		if (item.getNextReviewDate() == null) {
			item.setReviewIntervalDays(1);
			item.setNextReviewDate(today());
		}
		if (item.getNextReviewDate().isAfter(today())) {
			throw new IllegalArgumentException("This review is not due yet");
		}
		validateApproach(recalledApproach);
		validateMistake(mistakeTag, mistakeNote);
		int current = item.getReviewIntervalDays() == null ? 1 : item.getReviewIntervalDays();
		ReviewHistory history = new ReviewHistory();
		history.setItemId(item.getId());
		history.setItemTitle(item.getTitle());
		history.setUser(user);
		history.setChoice(choice);
		history.setReviewedOn(today());
		history.setIntervalDays(current);
		if ("Easy".equals(choice) && current == 21) {
			item.setMastered(true);
			item.setStatus("Mastered");
			item.setNextReviewDate(null);
			history.setNextReviewDate(null);
		} else {
			int next = switch (choice) {
				case "Easy" -> nextInterval(current);
				case "Hard" -> current;
				case "Forgot" -> 1;
				default -> throw new IllegalArgumentException("Choice must be Easy, Hard or Forgot");
			};
			item.setReviewIntervalDays(next);
			item.setNextReviewDate(today().plusDays(next));
			history.setNextReviewDate(item.getNextReviewDate());
		}
		reviewHistoryRepository.save(history);
		if (item.getApproach() == null || item.getApproach().isBlank()) item.setApproach(recalledApproach.trim());
		saveMistake(user, item, mistakeTag, mistakeNote, "Review");
		recordActivity(user, false);
		return repository.save(item);
	}

	@Transactional(readOnly = true)
	public ReviewContextDto getReviewContext(Integer id, Principal principal) {
		User user = getCurrentUser(principal);
		StudyItem item = repository.findByIdAndUser(id, user)
				.orElseThrow(() -> new NoSuchElementException("No item found with id " + id));
		if (!"LEETCODE".equals(item.getType()) || item.isMastered() || item.getNextReviewDate() == null
				|| item.getNextReviewDate().isAfter(today())) {
			throw new IllegalArgumentException("This item is not due for review");
		}
		var pastMistakes = mistakeEntryRepository.findByUserAndItemIdOrderByOccurredOnDescIdDesc(user, id).stream()
				.map(m -> new ReviewContextDto.MistakeDto(m.getTag(), m.getNote(), m.getEventType(), m.getOccurredOn().toString()))
				.toList();
		return new ReviewContextDto(item.getDescription(), item.getApproach(), pastMistakes);
	}

	public List<ReviewHistory> getReviewHistory(Integer id, Principal principal) {
		User user = getCurrentUser(principal);
		if (repository.findByIdAndUser(id, user).isEmpty()) {
			throw new NoSuchElementException("No item found with id " + id);
		}
		return reviewHistoryRepository.findByUserAndItemIdOrderByReviewedOnDescIdDesc(user, id);
	}

	private int nextInterval(int current) {
		for (int i = 0; i < REVIEW_INTERVALS.length - 1; i++) {
			if (REVIEW_INTERVALS[i] == current) return REVIEW_INTERVALS[i + 1];
		}
		return 21;
	}

	private LocalDate today() { return LocalDate.now(APP_ZONE); }

	private void validateApproach(String approach) {
		if (approach == null || approach.isBlank() || approach.length() > 2000) {
			throw new IllegalArgumentException("Write a one-line approach (maximum 2000 characters)");
		}
		long lines = approach.trim().split("\\R").length;
		if (lines != 1 || java.util.Arrays.stream(approach.trim().split("\\R")).anyMatch(String::isBlank)) {
			throw new IllegalArgumentException("Approach must contain exactly one non-empty line");
		}
	}

	private void validateMistake(String tag, String note) {
		if (tag == null || tag.isBlank()) {
			if (note != null && !note.isBlank()) throw new IllegalArgumentException("Choose a mistake tag before adding a note");
			return;
		}
		if (!List.of("Missed edge case", "Wrong pattern", "Time limit", "Off-by-one", "Other").contains(tag)) {
			throw new IllegalArgumentException("Invalid mistake tag");
		}
		if (note != null && note.length() > 2000) throw new IllegalArgumentException("Mistake note is too long");
	}

	private void saveMistake(User user, StudyItem item, String tag, String note, String eventType) {
		if (tag == null || tag.isBlank()) return;
		MistakeEntry entry = new MistakeEntry();
		entry.setUser(user);
		entry.setItemId(item.getId());
		entry.setItemTitle(item.getTitle());
		entry.setTag(tag);
		entry.setNote(note == null || note.isBlank() ? null : note.trim());
		entry.setEventType(eventType);
		entry.setOccurredOn(today());
		mistakeEntryRepository.save(entry);
	}

	private DailyActivity activityForToday(User user) {
		return dailyActivityRepository.findByUserAndActivityDate(user, today()).orElseGet(() -> {
			DailyActivity activity = new DailyActivity();
			activity.setUser(user);
			activity.setActivityDate(today());
			activity.setGoalSnapshot(user.getDailyGoal());
			return activity;
		});
	}

	private void recordActivity(User user, boolean solve) {
		DailyActivity activity = activityForToday(user);
		if (solve) activity.setSolves(activity.getSolves() + 1);
		else activity.setReviews(activity.getReviews() + 1);
		dailyActivityRepository.save(activity);
	}

	private void recordCompletion(User user) {
		DailyActivity activity = activityForToday(user);
		activity.setCompletions(activity.getCompletions() + 1);
		dailyActivityRepository.save(activity);
	}

	@Transactional
	public DashboardDto getDashboard(Principal principal) {
		User user = getCurrentUser(principal);
		LocalDate today = today();
		List<DailyActivity> all = dailyActivityRepository
				.findByUserAndActivityDateBetweenOrderByActivityDateAsc(user, LocalDate.of(1970, 1, 1), today);
		Map<LocalDate, DailyActivity> byDate = new java.util.HashMap<>();
		all.forEach(a -> byDate.put(a.getActivityDate(), a));
		DailyActivity todayActivity = byDate.get(today);
		int solves = todayActivity == null ? 0 : todayActivity.getSolves();
		int reviews = todayActivity == null ? 0 : todayActivity.getReviews();
		int progress = solves + reviews;
		int current = 0;
		LocalDate cursor = goalMet(todayActivity) ? today : today.minusDays(1);
		while (goalMet(byDate.get(cursor))) { current++; cursor = cursor.minusDays(1); }
		int longest = 0, run = 0;
		LocalDate previous = null;
		for (DailyActivity activity : all) {
			if (previous != null && !activity.getActivityDate().equals(previous.plusDays(1))) run = 0;
			if (goalMet(activity)) { run++; longest = Math.max(longest, run); }
			else run = 0;
			previous = activity.getActivityDate();
		}
		List<DashboardDto.ActivityDayDto> heatmap = new ArrayList<>();
		LocalDate start = today.minusDays(364);
		for (LocalDate date = start; !date.isAfter(today); date = date.plusDays(1)) {
			DailyActivity activity = byDate.get(date);
			int daySolves = activity == null ? 0 : activity.getSolves();
			int dayReviews = activity == null ? 0 : activity.getReviews();
			int completions = activity == null ? 0 : activity.getCompletions();
			int goal = activity == null ? user.getDailyGoal() : activity.getGoalSnapshot();
			heatmap.add(new DashboardDto.ActivityDayDto(date, daySolves, dayReviews, completions, goal,
					activity != null && daySolves + dayReviews >= goal));
		}
		Map<String, Long> counts = new LinkedHashMap<>();
		List.of("Missed edge case", "Wrong pattern", "Time limit", "Off-by-one", "Other")
				.forEach(tag -> counts.put(tag, 0L));
		for (MistakeEntry entry : mistakeEntryRepository.findByUser(user)) counts.computeIfPresent(entry.getTag(), (k, v) -> v + 1);
		return new DashboardDto(user.getDailyGoal(), solves, reviews, progress, current, longest, counts, heatmap);
	}

	@Transactional
	public int updateDailyGoal(int goal, Principal principal) {
		if (goal < 1 || goal > 100) throw new IllegalArgumentException("Daily goal must be between 1 and 100");
		User user = getCurrentUser(principal);
		user.setDailyGoal(goal);
		userRepository.save(user);
		dailyActivityRepository.findByUserAndActivityDate(user, today()).ifPresent(activity -> {
			activity.setGoalSnapshot(goal);
			dailyActivityRepository.save(activity);
		});
		return goal;
	}

	private boolean goalMet(DailyActivity activity) {
		return activity != null && activity.getSolves() + activity.getReviews() >= activity.getGoalSnapshot();
	}

	public void deleteItem(Integer id, Principal principal) {
		User user = getCurrentUser(principal);
		StudyItem item = repository.findByIdAndUser(id, user)
				.orElseThrow(() -> new NoSuchElementException("No item found with id " + id));
		repository.delete(item);
	}

	// Returns an error message if the status doesn't fit the type, otherwise null.
	private String checkStatus(String type, String status) {
		if (cleanStatus(status) == null) {
			return null; // status is optional
		}
		if (type.equals("LEETCODE") && !status.equals("Solved") && !status.equals("Revisit")) {
			return "Status for LEETCODE must be Solved or Revisit";
		}
		if (type.equals("ASSIGNMENT") && !status.equals("Pending") && !status.equals("Done")) {
			return "Status for ASSIGNMENT must be Pending or Done";
		}
		if (type.equals("NOTE")) {
			return "NOTE items don't have a status";
		}
		return null;
	}

	// Treats an empty status the same as no status.
	private String cleanStatus(String status) {
		return (status == null || status.isBlank()) ? null : status;
	}
}
