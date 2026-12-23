package com.example.studytracker.services;

import com.example.studytracker.entity.LearningEntry;
import com.example.studytracker.entity.User;
import com.example.studytracker.repository.LearningEntryRepository;
import com.example.studytracker.repository.UserRepository;
import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningEntryServiceTests {
	@Mock LearningEntryRepository entryRepository;
	@Mock UserRepository userRepository;

	private LearningEntryService service;
	private User user;
	private Principal principal;

	@BeforeEach
	void setUp() {
		service = new LearningEntryService(entryRepository, userRepository);
		user = new User();
		user.setEmail("learner@example.com");
		principal = () -> "learner@example.com";
		org.mockito.Mockito.lenient().when(userRepository.findByEmail(principal.getName())).thenReturn(Optional.of(user));
	}

	@Test
	void savingAgainTodayUpdatesTheExistingUserEntry() {
		LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
		LearningEntry existing = new LearningEntry();
		existing.setUser(user);
		existing.setEntryDate(today);
		existing.setText("Old reflection");
		when(entryRepository.findByUserAndEntryDate(user, today)).thenReturn(Optional.of(existing));
		when(entryRepository.save(any())).thenAnswer(call -> call.getArgument(0));

		var saved = service.saveToday("Updated reflection", principal);

		assertEquals(today, saved.date());
		assertEquals("Updated reflection", saved.text());
		assertSame(user, existing.getUser());
		verify(entryRepository).save(existing);
	}

	@Test
	void historyIsReadOnlyForTheAuthenticatedUserAndNewestFirst() {
		LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
		LearningEntry entry = new LearningEntry();
		entry.setUser(user);
		entry.setEntryDate(today);
		entry.setText("A private reflection");
		when(entryRepository.findByUserOrderByEntryDateDesc(user)).thenReturn(List.of(entry));

		var page = service.getEntries(principal);

		assertEquals(today, page.today());
		assertEquals("A private reflection", page.todayEntry().text());
		assertEquals(1, page.entries().size());
		verify(entryRepository).findByUserOrderByEntryDateDesc(eq(user));
	}

	@Test
	void rejectsEmptyAndOverlongEntries() {
		assertThrows(IllegalArgumentException.class, () -> service.saveToday("  ", principal));
		assertThrows(IllegalArgumentException.class, () -> service.saveToday("x".repeat(1001), principal));
		verifyNoInteractions(entryRepository);
	}
}
