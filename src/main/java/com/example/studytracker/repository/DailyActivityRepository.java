package com.example.studytracker.repository;

import com.example.studytracker.entity.DailyActivity;
import com.example.studytracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyActivityRepository extends JpaRepository<DailyActivity, Integer> {
	Optional<DailyActivity> findByUserAndActivityDate(User user, LocalDate activityDate);
	List<DailyActivity> findByUserAndActivityDateBetweenOrderByActivityDateAsc(User user, LocalDate from, LocalDate to);
}
