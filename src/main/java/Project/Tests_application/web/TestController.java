package Project.Tests_application.web;

import Project.Tests_application.service.TestService;
import Project.Tests_application.test.TestEntity;
import Project.Tests_application.user.UserRepository;
import Project.Tests_application.web.Dtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tests")
@Tag(name = "Tests", description = "Создание тестов, прохождение и результаты")
@SecurityRequirement(name = "basicAuth")
public class TestController {

    private final TestService testService;
    private final UserRepository users;

    public TestController(TestService testService, UserRepository users) {
        this.testService = testService;
        this.users = users;
    }

    private Long currentUserId(Authentication auth) {
        return users.findByUsername(auth.getName())
                .orElseThrow(() -> new Exceptions.NotFoundException("User not found"))
                .id();
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Создать тест (только TEACHER)")
    public TestEntity create(@RequestBody CreateTestRequest req, Authentication auth) {
        return testService.createTest(req.title(), currentUserId(auth));
    }

    @PostMapping("/{id}/questions")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Добавить вопрос (только TEACHER, ровно 1 правильный ответ)")
    public void addQuestion(
            @PathVariable Long id,
            @RequestBody AddQuestionRequest req,
            Authentication auth
    ) {
        testService.addQuestion(id, currentUserId(auth), req.text(), req.options());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Вопросы теста с правильными ответами (только TEACHER)")
    public List<TestQuestionDto> getForTeacher(@PathVariable Long id, Authentication auth) {
        return testService.getForTeacher(id, currentUserId(auth));
    }

    @GetMapping("/{id}/take")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Получить тест ученику (без правильных ответов)")
    public List<TestQuestionDto> getForStudent(@PathVariable Long id) {
        return testService.getForStudent(id);
    }

    @PostMapping("/{id}/attempts")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Отправить попытку (только STUDENT, одна попытка, тест OPEN)")
    public AttemptResponse submit(
            @PathVariable Long id,
            @RequestBody SubmitRequest req,
            Authentication auth
    ) {
        return testService.submitAttempt(id, currentUserId(auth), req.answers());
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Закрыть тест (только владелец TEACHER)")
    public void close(@PathVariable Long id, Authentication auth) {
        testService.closeTest(id, currentUserId(auth));
    }

    @GetMapping("/{id}/results")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Результаты теста (только владелец TEACHER)")
    public ResultsDto results(@PathVariable Long id, Authentication auth) {
        return testService.getResults(id, currentUserId(auth));
    }

    @DeleteMapping("/{testId}/questions/{questionId}")
    @PreAuthorize("hasRole('TEACHER')")
    @Operation(summary = "Удалить вопрос (только владелец TEACHER, без попыток)")
    public void deleteQuestion(
            @PathVariable Long testId,
            @PathVariable Long questionId,
            Authentication auth
    ) {
        testService.deleteQuestion(testId, questionId, currentUserId(auth));
    }

    @GetMapping("/by-title")
    @Operation(summary = "Найти тесты по названию (вернёт id для дальнейших запросов)")
    public List<TestEntity> findByTitle(@RequestParam String title) {
        return testService.findByTitle(title);
    }
}