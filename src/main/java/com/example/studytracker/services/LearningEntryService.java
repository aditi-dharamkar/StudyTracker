package com.example.studytracker.services;

import com.example.studytracker.dto.LearningEntriesDto;
import com.example.studytracker.entity.LearningEntry;
import com.example.studytracker.entity.User;
import com.example.studytracker.repository.LearningEntryRepository;
import com.example.studytracker.repository.UserRepository;
import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LearningEntryService {
	private static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");
	private final LearningEntryRepository learningEntryRepository;
	private final UserRepository userRepository;

	public LearningEntryService(LearningEntryRepository learningEntryRepository, UserRepository userRepository) {
		this.learningEntryRepository = learningEntryRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public LearningEntriesDto getEntries(Principal principal) {
		User user = currentUser(principal);
		LocalDate today = today();
		List<LearningEntriesDto.LearningEntryDto> entries = learningEntryRepository
				.findByUserOrderByEntryDateDesc(user).stream()
				.map(entry -> new LearningEntriesDto.LearningEntryDto(entry.getEntryDate(), entry.getText()))
				.toList();
		LearningEntriesDto.LearningEntryDto todayEntry = entries.stream()
				.filter(entry -> entry.date().equals(today)).findFirst().orElse(null);
		return new LearningEntriesDto(today, todayEntry, entries);
	}

	@Transactional
	public LearningEntriesDto.LearningEntryDto saveToday(String text, Principal principal) {
		if (text == null || text.isBlank()) throw new IllegalArgumentException("Learning entry cannot be empty");
		if (text.length() > 1000) throw new IllegalArgumentException("Learning entry cannot exceed 1000 characters");
		User user = currentUser(principal);
		LocalDate today = today();
		LearningEntry entry = learningEntryRepository.findByUserAndEntryDate(user, today)
				.orElseGet(() -> {
					LearningEntry created = new LearningEntry();
					created.setUser(user);
					created.setEntryDate(today);
					return created;
				});
		entry.setText(text.trim());
		LearningEntry saved = learningEntryRepository.save(entry);
		return new LearningEntriesDto.LearningEntryDto(saved.getEntryDate(), saved.getText());
	}

	private User currentUser(Principal principal) {
		if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
		return userRepository.findByEmail(principal.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
	}

	private LocalDate today() { return LocalDate.now(APP_ZONE); }
}
