package com.example.organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Position {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private String level;

    protected Position() {}

    Position(String title, String level) {
        this.title = title;
        this.level = level;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getLevel() { return level; }
}
