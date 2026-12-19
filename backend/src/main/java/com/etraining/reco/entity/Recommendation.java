package com.etraining.reco.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Une analyse IA persistée (table recommendations, modélisée en Séance 2). */
@Entity
@Table(name = "recommendations")
public class Recommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "candidate_id", nullable = false)
    private Long candidateId;

    @Column(name = "profile_snapshot", nullable = false, columnDefinition = "text")
    private String profileSnapshot;

    @Column(nullable = false, length = 30)
    private String strategy;

    @Column(name = "model_version", nullable = false, length = 50)
    private String modelVersion;

    @Column(nullable = false, length = 20)
    private String status = "SUCCESS";

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> warnings = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_output_json", columnDefinition = "jsonb")
    private Map<String, Object> rawOutputJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "recommendation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemRank ASC")
    private List<RecommendationItem> items = new ArrayList<>();

    protected Recommendation() {
    }

    public Recommendation(Long candidateId, String profileSnapshot, String strategy, String modelVersion,
                          Integer latencyMs, List<String> warnings, Map<String, Object> rawOutputJson) {
        this.candidateId = candidateId;
        this.profileSnapshot = profileSnapshot;
        this.strategy = strategy;
        this.modelVersion = modelVersion;
        this.latencyMs = latencyMs;
        this.warnings = warnings;
        this.rawOutputJson = rawOutputJson;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Ajoute un item en maintenant les deux côtés de la relation. */
    public void addItem(RecommendationItem item) {
        item.setRecommendation(this);
        items.add(item);
    }

    public Long getId() {
        return id;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public String getStrategy() {
        return strategy;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public Integer getLatencyMs() {
        return latencyMs;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public List<RecommendationItem> getItems() {
        return items;
    }
}
