package com.example.studytracker.controller;

import com.example.studytracker.dto.LearningEntriesDto;
import com.example.studytracker.dto.LearningEntryRequest;
import com.example.studytracker.services.LearningEntryService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/learning")
public class LearningEntryController {
	private final LearningEntryService learningEntryService;

	public LearningEntryController(LearningEntryService learningEntryService) {
		this.learningEntryService = learningEntryService;
	}

	@GetMapping
	public LearningEntriesDto getEntries(Principal principal) {
		return learningEntryService.getEntries(principal);
	}

	@PutMapping("/today")
	public LearningEntriesDto.LearningEntryDto saveToday(@Valid @RequestBody LearningEntryRequest request,
			Principal principal) {
		return learningEntryService.saveToday(request.getText(), principal);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<?> handleValidationError(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getDefaultMessage()).sorted().collect(Collectors.joining(", "));
		return ResponseEntity.badRequest().body(Map.of("error", message));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<?> handleBadRequest(IllegalArgumentException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
	}
}
