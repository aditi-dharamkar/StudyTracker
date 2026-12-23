package com.example.studytracker.dto;

import java.util.List;

public record ReviewContextDto(String description, String approach, List<MistakeDto> mistakes) {
	public record MistakeDto(String tag, String note, String eventType, String occurredOn) { }
}
