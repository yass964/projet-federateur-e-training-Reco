package com.etraining.reco.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

/** Une ligne du top 3 (table recommendation_items). */
@Entity
@Table(name = "recommendation_items")
public class RecommendationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recommendation_id", nullable = false)
    private Recommendation recommendation;

    @Column(name = "theme_id", nullable = false)
    private Long themeId;

    @Column(name = "rank", nullable = false)
    private short itemRank;

    @Column(nullable = false)
    private float score;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_keywords", nullable = false, columnDefinition = "jsonb")
    private List<String> matchedKeywords;

    @Column(nullable = false, columnDefinition = "text")
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected RecommendationItem() {
    }

    public RecommendationItem(Long themeId, int itemRank, float score, List<String> matchedKeywords, String reason) {
        this.themeId = themeId;
        this.itemRank = (short) itemRank;
        this.score = score;
        this.matchedKeywords = matchedKeywords;
        this.reason = reason;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    void setRecommendation(Recommendation recommendation) {
        this.recommendation = recommendation;
    }

    public Long getThemeId() {
        return themeId;
    }

    public int getItemRank() {
        return itemRank;
    }

    public float getScore() {
        return score;
    }

    public List<String> getMatchedKeywords() {
        return matchedKeywords;
    }

    public String getReason() {
        return reason;
    }
}
