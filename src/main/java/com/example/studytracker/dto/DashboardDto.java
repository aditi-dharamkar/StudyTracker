package com.example.studytracker.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DashboardDto(int dailyGoal, int solvesToday, int reviewsToday, int progressToday,
		int currentStreak, int longestStreak, Map<String, Long> mistakeCounts,
		List<ActivityDayDto> activity) {
	public record ActivityDayDto(LocalDate date, int solves, int reviews, int completions, int goal, boolean goalMet) { }
}
