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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;

@Entity
@Table(name = "learning_entries", uniqueConstraints = @UniqueConstraint(
		name = "uk_learning_user_date", columnNames = {"user_id", "entry_date"}))
public class LearningEntry {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	@JsonIgnore
	private User user;

	@Column(name = "entry_date", nullable = false)
	private LocalDate entryDate;

	@Column(nullable = false, length = 1000)
	private String text;

	public Integer getId() { return id; }
	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }
	public LocalDate getEntryDate() { return entryDate; }
	public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }
	public String getText() { return text; }
	public void setText(String text) { this.text = text; }
}
