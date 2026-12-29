package Project.Tests_application.question;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class QuestionRepository {

    private final JdbcTemplate jdbc;

    public QuestionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insertQuestion(Long testId, String text, int orderNum) {
        Long id = jdbc.queryForObject(
                "INSERT INTO questions(test_id, text, order_num) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                testId, text, orderNum
        );
        return id == null ? -1L : id;
    }

    public long insertOption(Long questionId, String text, boolean correct, int orderNum) {
        Long id = jdbc.queryForObject(
                "INSERT INTO options(question_id, text, correct, order_num) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class,
                questionId, text, correct, orderNum
        );
        return id == null ? -1L : id;
    }

    public List<QuestionEntity> findByTestId(Long testId) {
        return jdbc.query(
                "SELECT id, test_id, text, order_num FROM questions WHERE test_id = ? ORDER BY order_num",
                (rs, i) -> new QuestionEntity(
                        rs.getLong("id"),
                        rs.getLong("test_id"),
                        rs.getString("text"),
                        rs.getInt("order_num")
                ),
                testId
        );
    }

    public Map<Long, List<OptionEntity>> optionsByTestId(Long testId) {
        return jdbc.query(
                "SELECT o.id, o.question_id, o.text, o.correct, o.order_num " +
                        "FROM options o JOIN questions q ON q.id = o.question_id " +
                        "WHERE q.test_id = ? ORDER BY o.question_id, o.order_num",
                (rs, i) -> new OptionEntity(
                        rs.getLong("id"),
                        rs.getLong("question_id"),
                        rs.getString("text"),
                        rs.getBoolean("correct"),
                        rs.getInt("order_num")
                ),
                testId
        ).stream().collect(Collectors.groupingBy(OptionEntity::questionId));
    }

    public Optional<QuestionEntity> findById(Long id) {
        return jdbc.query(
                "SELECT id, test_id, text, order_num FROM questions WHERE id = ?",
                (rs, i) -> new QuestionEntity(
                        rs.getLong("id"),
                        rs.getLong("test_id"),
                        rs.getString("text"),
                        rs.getInt("order_num")
                ),
                id
        ).stream().findFirst();
    }

    public void deleteById(Long id) {
        jdbc.update("DELETE FROM questions WHERE id = ?", id);
    }
}