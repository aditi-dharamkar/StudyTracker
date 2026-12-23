package com.example.studytracker.repository;

import com.example.studytracker.entity.MistakeEntry;
import com.example.studytracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MistakeEntryRepository extends JpaRepository<MistakeEntry, Integer> {
	List<MistakeEntry> findByUserAndItemIdOrderByOccurredOnDescIdDesc(User user, Integer itemId);
	List<MistakeEntry> findByUser(User user);
}
