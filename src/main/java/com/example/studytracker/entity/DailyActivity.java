package com.example.studytracker.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "daily_activity", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "activity_date"}))
public class DailyActivity {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Integer id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private User user;
	@Column(name = "activity_date", nullable = false) private LocalDate activityDate;
	@Column(name = "solves", nullable = false) private int solves;
	@Column(name = "reviews", nullable = false) private int reviews;
	@Column(name = "completions", nullable = false, columnDefinition = "INTEGER DEFAULT 0") private int completions;
	@Column(name = "goal_snapshot", nullable = false) private int goalSnapshot;
	public Integer getId() { return id; }
	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }
	public LocalDate getActivityDate() { return activityDate; }
	public void setActivityDate(LocalDate activityDate) { this.activityDate = activityDate; }
	public int getSolves() { return solves; }
	public void setSolves(int solves) { this.solves = solves; }
	public int getReviews() { return reviews; }
	public void setReviews(int reviews) { this.reviews = reviews; }
	public int getCompletions() { return completions; }
	public void setCompletions(int completions) { this.completions = completions; }
	public int getGoalSnapshot() { return goalSnapshot; }
	public void setGoalSnapshot(int goalSnapshot) { this.goalSnapshot = goalSnapshot; }
}
