package com.example.studytracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ReviewRequest {
	@NotBlank(message = "Review choice is required")
	@Pattern(regexp = "Easy|Hard|Forgot", message = "Choice must be Easy, Hard or Forgot")
	private String choice;
	private String recalledApproach;
	private String mistakeTag;
	private String mistakeNote;
	public String getChoice() { return choice; }
	public void setChoice(String choice) { this.choice = choice; }
	public String getRecalledApproach() { return recalledApproach; }
	public void setRecalledApproach(String recalledApproach) { this.recalledApproach = recalledApproach; }
	public String getMistakeTag() { return mistakeTag; }
	public void setMistakeTag(String mistakeTag) { this.mistakeTag = mistakeTag; }
	public String getMistakeNote() { return mistakeNote; }
	public void setMistakeNote(String mistakeNote) { this.mistakeNote = mistakeNote; }
}
