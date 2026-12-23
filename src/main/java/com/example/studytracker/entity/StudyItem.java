package com.example.studytracker.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.time.LocalDateTime;

// This class maps to one row in the study_items table.
@Entity
@Table(name = "study_items")
public class StudyItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY) // MySQL auto increment
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	@JsonIgnore
	private User user;

	@NotBlank(message = "Type is required")
	@Pattern(regexp = "LEETCODE|ASSIGNMENT|NOTE", message = "Type must be LEETCODE, ASSIGNMENT or NOTE")
	@Column(length = 20, nullable = false)
	private String type;

	@NotBlank(message = "Title is required")
	@Column(length = 200, nullable = false)
	private String title;

	// A TEXT column can hold about 65,000 bytes, so this limit always fits.
	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(columnDefinition = "TEXT")
	private String approach;

	// The controller checks that the status matches the type.
	@Column(length = 20)
	private String status;

	@Column(name = "due_date")
	private LocalDate dueDate;

	@Column(name = "next_review_date")
	private LocalDate nextReviewDate;

	@Column(name = "review_interval_days")
	private Integer reviewIntervalDays;

	@Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
	private boolean mastered;

	@Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
	private LocalDateTime createdAt;

	// Runs automatically just before a new item is saved.
	@PrePersist
	void setCreationTime() {
		createdAt = LocalDateTime.now();
	}

	// Getters and setters

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public String getApproach() { return approach; }
	public void setApproach(String approach) { this.approach = approach; }

	public void setDescription(String description) {
		this.description = description;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDate getDueDate() {
		return dueDate;
	}

	public LocalDate getNextReviewDate() { return nextReviewDate; }
	public void setNextReviewDate(LocalDate nextReviewDate) { this.nextReviewDate = nextReviewDate; }
	public Integer getReviewIntervalDays() { return reviewIntervalDays; }
	public void setReviewIntervalDays(Integer reviewIntervalDays) { this.reviewIntervalDays = reviewIntervalDays; }
	public boolean isMastered() { return mastered; }
	public void setMastered(boolean mastered) { this.mastered = mastered; }

	public void setDueDate(LocalDate dueDate) {
		this.dueDate = dueDate;
	}

	// No setter here: the creation time should never be changed by a request.
	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
