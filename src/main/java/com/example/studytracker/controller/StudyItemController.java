package com.example.studytracker.controller;

import com.example.studytracker.dto.StudyItemDto;
import com.example.studytracker.entity.StudyItem;
import com.example.studytracker.entity.ReviewHistory;
import com.example.studytracker.dto.ReviewRequest;
import com.example.studytracker.dto.ReviewQueueItemDto;
import com.example.studytracker.dto.ReviewContextDto;
import com.example.studytracker.dto.DashboardDto;
import com.example.studytracker.dto.DailyGoalRequest;
import com.example.studytracker.services.StudyItemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

// Handles all the /api/items requests and returns JSON.
@RestController
@RequestMapping("/api/items")
public class StudyItemController {

	private final StudyItemService studyItemService;

	// Spring passes in the service for us.
	public StudyItemController(StudyItemService studyItemService) {
		this.studyItemService = studyItemService;
	}

	// GET /api/items, with optional ?type=LEETCODE and ?search=keyword
	@GetMapping
	public List<StudyItem> getItems(
			@RequestParam(required = false) String type,
			@RequestParam(required = false) String search,
			Principal principal) {
		return studyItemService.getItems(type, search, principal);
	}

	@GetMapping("/reviews/due")
	public List<ReviewQueueItemDto> getDueReviews(Principal principal) {
		return studyItemService.getDueReviews(principal);
	}

	@PostMapping("/{id}/reviews")
	public ResponseEntity<StudyItem> review(@PathVariable Integer id,
			@Valid @RequestBody ReviewRequest request, Principal principal) {
		return ResponseEntity.ok(studyItemService.review(id, request.getChoice(), request.getRecalledApproach(),
				request.getMistakeTag(), request.getMistakeNote(), principal));
	}

	@GetMapping("/{id}/review-context")
	public ReviewContextDto getReviewContext(@PathVariable Integer id, Principal principal) {
		return studyItemService.getReviewContext(id, principal);
	}

	@GetMapping("/{id}/reviews")
	public List<ReviewHistory> getReviewHistory(@PathVariable Integer id, Principal principal) {
		return studyItemService.getReviewHistory(id, principal);
	}

	// POST /api/items: add a new item for the logged in user
	@PostMapping
	public ResponseEntity<?> addItem(@Valid @RequestBody StudyItemDto dto, Principal principal) {
		StudyItem saved = studyItemService.addItem(dto, principal);
		return ResponseEntity.status(HttpStatus.CREATED).body(saved);
	}

	// PATCH /api/items/5/done: mark item 5 as finished (only if owned by current user)
	@PatchMapping("/{id}/done")
	public ResponseEntity<?> markAsDone(@PathVariable Integer id,
			@RequestBody(required = false) Map<String, String> data, Principal principal) {
		Map<String, String> body = data == null ? Map.of() : data;
		return ResponseEntity.ok(studyItemService.markAsDone(id, body.get("approach"),
				body.get("mistakeTag"), body.get("mistakeNote"), principal));
	}

	@GetMapping("/dashboard")
	public DashboardDto dashboard(Principal principal) { return studyItemService.getDashboard(principal); }

	@PutMapping("/dashboard/goal")
	public Map<String, Integer> updateGoal(@Valid @RequestBody DailyGoalRequest request, Principal principal) {
		return Map.of("dailyGoal", studyItemService.updateDailyGoal(request.getDailyGoal(), principal));
	}

	// DELETE /api/items/5: delete item 5 (only if owned by current user)
	@DeleteMapping("/{id}")
	public ResponseEntity<?> deleteItem(@PathVariable Integer id, Principal principal) {
		studyItemService.deleteItem(id, principal);
		return ResponseEntity.noContent().build(); // 204: success, nothing to send back
	}

	// Runs when a @Valid check fails, such as a missing title.
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<?> handleValidationError(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getDefaultMessage())
				.sorted()
				.collect(Collectors.joining(", "));
		return errorResponse(HttpStatus.BAD_REQUEST, message);
	}

	// Runs when the JSON can't be read, such as a badly formatted date.
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<?> handleUnreadableJson(HttpMessageNotReadableException ex) {
		return errorResponse(HttpStatus.BAD_REQUEST,
				"Invalid request data. Check the JSON, and use YYYY-MM-DD for the due date.");
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<?> handleBadRequest(IllegalArgumentException ex) {
		return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(NoSuchElementException.class)
	public ResponseEntity<?> handleNotFound(NoSuchElementException ex) {
		return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	// Builds the JSON error reply, for example {"error": "Title is required"}.
	private ResponseEntity<?> errorResponse(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(Map.of("error", message));
	}
}
