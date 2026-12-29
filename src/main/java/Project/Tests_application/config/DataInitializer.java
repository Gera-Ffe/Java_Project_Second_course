package Project.Tests_application.config;

import Project.Tests_application.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataInitializer(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.findByUsername("teacher").isPresent()) {
            return;
        }
        users.insert("teacher", encoder.encode("teacher"), "TEACHER");
        users.insert("alice", encoder.encode("alice"), "STUDENT");
        users.insert("bob", encoder.encode("bob"), "STUDENT");
    }
}