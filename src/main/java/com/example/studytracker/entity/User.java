package com.example.studytracker.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "daily_goal", nullable = false, columnDefinition = "INTEGER DEFAULT 1")
    private int dailyGoal = 1;

    public User() {
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getDailyGoal() { 
        return dailyGoal; 
    }
    public void setDailyGoal(int dailyGoal) { 
        this.dailyGoal = dailyGoal;
     }

}
