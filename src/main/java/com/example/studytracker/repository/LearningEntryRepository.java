package com.example.studytracker.repository;

import com.example.studytracker.entity.LearningEntry;
import com.example.studytracker.entity.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningEntryRepository extends JpaRepository<LearningEntry, Integer> {
	Optional<LearningEntry> findByUserAndEntryDate(User user, LocalDate entryDate);
	List<LearningEntry> findByUserOrderByEntryDateDesc(User user);
}
