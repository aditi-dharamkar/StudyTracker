package com.example.studytracker.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class DailyGoalRequest {
	@Min(value = 1, message = "Daily goal must be at least 1")
	@Max(value = 100, message = "Daily goal cannot exceed 100")
	private int dailyGoal;
	public int getDailyGoal() { return dailyGoal; }
	public void setDailyGoal(int dailyGoal) { this.dailyGoal = dailyGoal; }
}
