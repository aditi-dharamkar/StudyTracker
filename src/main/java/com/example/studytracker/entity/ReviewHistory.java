package com.example.studytracker.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "review_history")
public class ReviewHistory {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(name = "item_id")
	private Integer itemId;

	@Column(name = "item_title", nullable = false, length = 200)
	private String itemTitle;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	@JsonIgnore
	private User user;

	@Column(nullable = false, length = 10)
	private String choice;

	@Column(name = "reviewed_on", nullable = false)
	private LocalDate reviewedOn;

	@Column(name = "interval_days", nullable = false)
	private int intervalDays;

	@Column(name = "next_review_date")
	private LocalDate nextReviewDate;

	public Integer getId() { return id; }
	public Integer getItemId() { return itemId; }
	public void setItemId(Integer itemId) { this.itemId = itemId; }
	public String getItemTitle() { return itemTitle; }
	public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }
	public String getChoice() { return choice; }
	public void setChoice(String choice) { this.choice = choice; }
	public LocalDate getReviewedOn() { return reviewedOn; }
	public void setReviewedOn(LocalDate reviewedOn) { this.reviewedOn = reviewedOn; }
	public int getIntervalDays() { return intervalDays; }
	public void setIntervalDays(int intervalDays) { this.intervalDays = intervalDays; }
	public LocalDate getNextReviewDate() { return nextReviewDate; }
	public void setNextReviewDate(LocalDate nextReviewDate) { this.nextReviewDate = nextReviewDate; }
}
