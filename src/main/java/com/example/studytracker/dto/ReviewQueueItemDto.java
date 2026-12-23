package com.example.studytracker.dto;

import java.time.LocalDate;

// Deliberately excludes description and saved approach until the Reveal request.
public record ReviewQueueItemDto(Integer id, String type, String title, String status,
		LocalDate dueDate, boolean reviewDue, Integer reviewIntervalDays) { }
