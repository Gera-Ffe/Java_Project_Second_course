package Project.Tests_application.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<User> findByUsername(String username) {
        return jdbc.query(
                "SELECT id, username, password_hash, role FROM users WHERE username = ?",
                (rs, i) -> new User(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("role")
                ),
                username
        ).stream().findFirst();
    }

    public Optional<User> findById(Long id) {
        return jdbc.query(
                "SELECT id, username, password_hash, role FROM users WHERE id = ?",
                (rs, i) -> new User(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("role")
                ),
                id
        ).stream().findFirst();
    }

    public long insert(String username, String passwordHash, String role) {
        Long id = jdbc.queryForObject(
                "INSERT INTO users(username, password_hash, role) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                username, passwordHash, role
        );
        return id == null ? -1L : id;
    }
}