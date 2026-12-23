package com.example.studytracker.dto;

import java.time.LocalDate;
import java.util.List;

public record LearningEntriesDto(LocalDate today, LearningEntryDto todayEntry, List<LearningEntryDto> entries) {
	public record LearningEntryDto(LocalDate date, String text) { }
}
