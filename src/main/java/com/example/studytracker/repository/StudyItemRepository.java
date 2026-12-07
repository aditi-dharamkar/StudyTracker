package com.example.studytracker.repository;

import com.example.studytracker.entity.StudyItem;
import com.example.studytracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Spring writes the SQL for us, based on each method's name.
public interface StudyItemRepository extends JpaRepository<StudyItem, Integer> {

	// All items for one user
	List<StudyItem> findByUser(User user);

	// All items of one type for a user
	List<StudyItem> findByUserAndType(User user, String type);

	// Title contains keyword for a user
	List<StudyItem> findByUserAndTitleContainingIgnoreCase(User user, String keyword);

	// Same search, but only inside one type for a user
	List<StudyItem> findByUserAndTypeAndTitleContainingIgnoreCase(User user, String type, String keyword);

	// Single item belonging to user
	Optional<StudyItem> findByIdAndUser(Integer id, User user);
}
