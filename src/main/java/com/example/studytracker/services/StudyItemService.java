package com.example.studytracker.services;

import com.example.studytracker.dto.StudyItemDto;
import com.example.studytracker.entity.StudyItem;
import com.example.studytracker.entity.User;
import com.example.studytracker.repository.StudyItemRepository;
import com.example.studytracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class StudyItemService {

	private final StudyItemRepository repository;
	private final UserRepository userRepository;

	public StudyItemService(StudyItemRepository repository, UserRepository userRepository) {
		this.repository = repository;
		this.userRepository = userRepository;
	}

	private User getCurrentUser(Principal principal) {
		if (principal == null) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
		}
		return userRepository.findByEmail(principal.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
	}

	public List<StudyItem> getItems(String type, String search, Principal principal) {
		User user = getCurrentUser(principal);
		boolean hasType = type != null && !type.isBlank();
		boolean hasSearch = search != null && !search.isBlank();

		if (hasType && hasSearch) {
			return repository.findByUserAndTypeAndTitleContainingIgnoreCase(user, type, search.trim());
		}
		if (hasType) {
			return repository.findByUserAndType(user, type);
		}
		if (hasSearch) {
			return repository.findByUserAndTitleContainingIgnoreCase(user, search.trim());
		}
		return repository.findByUser(user);
	}

	public StudyItem addItem(StudyItemDto dto, Principal principal) {
		User user = getCurrentUser(principal);
		String statusError = checkStatus(dto.getType(), dto.getStatus());
		if (statusError != null) {
			throw new IllegalArgumentException(statusError);
		}

		// Copy the values from the DTO into a new entity associated with the current user.
		StudyItem item = new StudyItem();
		item.setUser(user);
		item.setType(dto.getType());
		item.setTitle(dto.getTitle());
		item.setDescription(dto.getDescription());
		item.setStatus(cleanStatus(dto.getStatus()));
		item.setDueDate(dto.getDueDate());

		return repository.save(item);
	}

	public StudyItem markAsDone(Integer id, Principal principal) {
		User user = getCurrentUser(principal);
		StudyItem item = repository.findByIdAndUser(id, user)
				.orElseThrow(() -> new NoSuchElementException("No item found with id " + id));

		// Each type has its own "finished" status.
		if (item.getType().equals("LEETCODE")) {
			item.setStatus("Solved");
		} else if (item.getType().equals("ASSIGNMENT")) {
			item.setStatus("Done");
		} else {
			throw new IllegalArgumentException("NOTE items don't have a status");
		}
		return repository.save(item);
	}

	public void deleteItem(Integer id, Principal principal) {
		User user = getCurrentUser(principal);
		StudyItem item = repository.findByIdAndUser(id, user)
				.orElseThrow(() -> new NoSuchElementException("No item found with id " + id));
		repository.delete(item);
	}

	// Returns an error message if the status doesn't fit the type, otherwise null.
	private String checkStatus(String type, String status) {
		if (cleanStatus(status) == null) {
			return null; // status is optional
		}
		if (type.equals("LEETCODE") && !status.equals("Solved") && !status.equals("Revisit")) {
			return "Status for LEETCODE must be Solved or Revisit";
		}
		if (type.equals("ASSIGNMENT") && !status.equals("Pending") && !status.equals("Done")) {
			return "Status for ASSIGNMENT must be Pending or Done";
		}
		if (type.equals("NOTE")) {
			return "NOTE items don't have a status";
		}
		return null;
	}

	// Treats an empty status the same as no status.
	private String cleanStatus(String status) {
		return (status == null || status.isBlank()) ? null : status;
	}
}
