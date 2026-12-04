package com.techmiss.textanalyzer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "analyses")
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false, unique = true)
    private Submission submission;

    @Column(name = "analysis_text", nullable = false, columnDefinition = "TEXT")
    private String analysisText;

    @Column(name = "word_count", nullable = false)
    private int wordCount;

    @Column(name = "model_used", nullable = false, length = 100)
    private String modelUsed;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected Analysis() {
    }

    public Analysis(Submission submission, String analysisText, int wordCount, String modelUsed) {
        this.submission = submission;
        this.analysisText = analysisText;
        this.wordCount = wordCount;
        this.modelUsed = modelUsed;
    }

    public String getAnalysisText() {
        return analysisText;
    }

    public int getWordCount() {
        return wordCount;
    }

    public String getModelUsed() {
        return modelUsed;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
