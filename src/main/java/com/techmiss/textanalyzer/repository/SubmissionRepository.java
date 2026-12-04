package com.techmiss.textanalyzer.repository;

import com.techmiss.textanalyzer.entity.Submission;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    @EntityGraph(attributePaths = "analysis")
    List<Submission> findTop25ByUser_EmailOrderByCreatedAtDesc(String email);

    @EntityGraph(attributePaths = {"items", "analysis"})
    Optional<Submission> findByIdAndUser_Email(Long id, String email);
}
