package com.example.studytracker.dto;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class StudyItemDto {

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

    private String approach;
    private String mistakeTag;
    private String mistakeNote;

    // The controller checks that the status matches the type.
    @Column(length = 20)
    private String status;

    @Column(name = "due_date")
    private LocalDate dueDate;

    // Getters and setters (Spring needs these to fill the DTO from JSON)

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
    public String getMistakeTag() { return mistakeTag; }
    public void setMistakeTag(String mistakeTag) { this.mistakeTag = mistakeTag; }
    public String getMistakeNote() { return mistakeNote; }
    public void setMistakeNote(String mistakeNote) { this.mistakeNote = mistakeNote; }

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

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }
}
