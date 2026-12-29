package Project.Tests_application.attempt;

import java.time.LocalDateTime;

public record AttemptEntity(
        Long id,
        Long testId,
        Long studentId,
        int score,
        int totalQuestions,
        LocalDateTime submittedAt
) {
}