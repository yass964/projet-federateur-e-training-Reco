package com.etraining.reco.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

/** Thème de formation (table themes). Lecture seule : le CRUD des thèmes relève d'une autre séance. */
@Entity
@Table(name = "themes")
public class Theme {

    @Id
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    @Column(nullable = false)
    private String prerequisites;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "theme_keywords", joinColumns = @JoinColumn(name = "theme_id"))
    @Column(name = "keyword")
    private Set<String> keywords = new LinkedHashSet<>();

    protected Theme() {
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Level getLevel() {
        return level;
    }

    public String getPrerequisites() {
        return prerequisites;
    }

    public boolean isActive() {
        return active;
    }

    public Set<String> getKeywords() {
        return keywords;
    }
}
