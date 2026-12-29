package Project.Tests_application.attempt;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AttemptRepository {

    private final JdbcTemplate jdbc;

    public AttemptRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(Long testId, Long studentId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM attempts WHERE test_id = ? AND student_id = ?",
                Integer.class,
                testId, studentId
        );
        return count != null && count > 0;
    }

    public long insertAttempt(Long testId, Long studentId, int score, int total) {
        Long id = jdbc.queryForObject(
                "INSERT INTO attempts(test_id, student_id, score, total_questions) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class,
                testId, studentId, score, total
        );
        return id == null ? -1L : id;
    }

    public void insertAnswer(Long attemptId, Long questionId, Long optionId) {
        jdbc.update(
                "INSERT INTO answers(attempt_id, question_id, option_id) VALUES (?, ?, ?)",
                attemptId, questionId, optionId
        );
    }

    public List<AttemptEntity> findByTestId(Long testId) {
        return jdbc.query(
                "SELECT id, test_id, student_id, score, total_questions, submitted_at " +
                        "FROM attempts WHERE test_id = ? ORDER BY submitted_at",
                (rs, i) -> new AttemptEntity(
                        rs.getLong("id"),
                        rs.getLong("test_id"),
                        rs.getLong("student_id"),
                        rs.getInt("score"),
                        rs.getInt("total_questions"),
                        rs.getTimestamp("submitted_at").toLocalDateTime()
                ),
                testId
        );
    }

    public List<AnswerEntity> findByAttemptId(Long attemptId) {
        return jdbc.query(
                "SELECT id, attempt_id, question_id, option_id FROM answers WHERE attempt_id = ?",
                (rs, i) -> new AnswerEntity(
                        rs.getLong("id"),
                        rs.getLong("attempt_id"),
                        rs.getLong("question_id"),
                        rs.getLong("option_id")
                ),
                attemptId
        );
    }

    public boolean hasAnyAttempts(Long testId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM attempts WHERE test_id = ?",
                Integer.class,
                testId
        );
        return count != null && count > 0;
    }
}