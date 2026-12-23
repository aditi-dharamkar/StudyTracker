package com.example.studytracker.repository;

import com.example.studytracker.entity.ReviewHistory;
import com.example.studytracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewHistoryRepository extends JpaRepository<ReviewHistory, Integer> {
	List<ReviewHistory> findByUserAndItemIdOrderByReviewedOnDescIdDesc(User user, Integer itemId);
}
