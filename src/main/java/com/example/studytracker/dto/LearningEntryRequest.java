package com.example.studytracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class LearningEntryRequest {
	@NotBlank(message = "Learning entry cannot be empty")
	@Size(max = 1000, message = "Learning entry cannot exceed 1000 characters")
	private String text;
	public String getText() { return text; }
	public void setText(String text) { this.text = text; }
}
