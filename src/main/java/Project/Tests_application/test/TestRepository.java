package Project.Tests_application.test;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TestRepository {

    private final JdbcTemplate jdbc;

    public TestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(String title, Long teacherId) {
        Long id = jdbc.queryForObject(
                "INSERT INTO tests(title, teacher_id) VALUES (?, ?) RETURNING id",
                Long.class,
                title, teacherId
        );
        return id == null ? -1L : id;
    }

    public Optional<TestEntity> findById(Long id) {
        return jdbc.query(
                "SELECT id, title, teacher_id, status FROM tests WHERE id = ?",
                (rs, i) -> new TestEntity(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getLong("teacher_id"),
                        TestStatus.valueOf(rs.getString("status"))
                ),
                id
        ).stream().findFirst();
    }

    public void close(Long id) {
        jdbc.update("UPDATE tests SET status = 'CLOSED' WHERE id = ?", id);
    }

    public List<TestEntity> findByTitle(String title) {
        return jdbc.query(
                "SELECT id, title, teacher_id, status FROM tests " +
                        "WHERE LOWER(title) = LOWER(?) ORDER BY id",
                (rs, i) -> new TestEntity(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getLong("teacher_id"),
                        TestStatus.valueOf(rs.getString("status"))
                ),
                title
        );
    }
}