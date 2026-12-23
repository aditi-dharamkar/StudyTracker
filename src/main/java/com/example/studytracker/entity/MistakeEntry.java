package com.example.studytracker.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "mistake_entries")
public class MistakeEntry {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;
	@Column(name = "item_id") private Integer itemId;
	@Column(name = "item_title", nullable = false, length = 200) private String itemTitle;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) @JsonIgnore
	private User user;
	@Column(nullable = false, length = 40) private String tag;
	@Column(columnDefinition = "TEXT") private String note;
	@Column(nullable = false, length = 10) private String eventType;
	@Column(name = "occurred_on", nullable = false) private LocalDate occurredOn;

	public Integer getId() { return id; }
	public Integer getItemId() { return itemId; }
	public void setItemId(Integer itemId) { this.itemId = itemId; }
	public String getItemTitle() { return itemTitle; }
	public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }
	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }
	public String getTag() { return tag; }
	public void setTag(String tag) { this.tag = tag; }
	public String getNote() { return note; }
	public void setNote(String note) { this.note = note; }
	public String getEventType() { return eventType; }
	public void setEventType(String eventType) { this.eventType = eventType; }
	public LocalDate getOccurredOn() { return occurredOn; }
	public void setOccurredOn(LocalDate occurredOn) { this.occurredOn = occurredOn; }
}
