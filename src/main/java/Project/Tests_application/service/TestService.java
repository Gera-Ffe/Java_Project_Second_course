package Project.Tests_application.service;

import Project.Tests_application.attempt.AnswerEntity;
import Project.Tests_application.attempt.AttemptEntity;
import Project.Tests_application.attempt.AttemptRepository;
import Project.Tests_application.question.OptionEntity;
import Project.Tests_application.question.QuestionEntity;
import Project.Tests_application.question.QuestionRepository;
import Project.Tests_application.test.TestEntity;
import Project.Tests_application.test.TestRepository;
import Project.Tests_application.test.TestStatus;
import Project.Tests_application.user.User;
import Project.Tests_application.user.UserRepository;
import Project.Tests_application.web.Dtos.*;
import Project.Tests_application.web.Exceptions.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TestService {

    private final TestRepository testRepository;
    private final QuestionRepository questionRepository;
    private final AttemptRepository attemptRepository;
    private final UserRepository userRepository;

    public TestService(
            TestRepository testRepository,
            QuestionRepository questionRepository,
            AttemptRepository attemptRepository,
            UserRepository userRepository
    ) {
        this.testRepository = testRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TestEntity createTest(String title, Long teacherId) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Title is required");
        }
        long id = testRepository.insert(title, teacherId);
        return testRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Test not found"));
    }

    @Transactional
    public void addQuestion(Long testId, Long teacherId, String text, List<OptionInput> options) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));

        if (!test.teacherId().equals(teacherId)) {
            throw new ForbiddenException("Only the test owner can add questions");
        }
        if (test.status() == TestStatus.CLOSED) {
            throw new ConflictException("Test is closed");
        }
        if (text == null || text.isBlank()) {
            throw new BadRequestException("Question text is required");
        }
        if (options == null || options.size() < 2) {
            throw new BadRequestException("At least two options are required");
        }

        long correctCount = options.stream().filter(OptionInput::correct).count();
        if (correctCount != 1) {
            throw new BadRequestException("Exactly one correct option is required");
        }

        int orderNum = questionRepository.findByTestId(testId).stream()
                .mapToInt(QuestionEntity::orderNum)
                .max()
                .orElse(0) + 1;
        long questionId = questionRepository.insertQuestion(testId, text, orderNum);

        for (int i = 0; i < options.size(); i++) {
            OptionInput opt = options.get(i);
            if (opt.text() == null || opt.text().isBlank()) {
                throw new BadRequestException("Option text is required");
            }
            questionRepository.insertOption(questionId, opt.text(), opt.correct(), i + 1);
        }
    }

    public List<TestQuestionDto> getForTeacher(Long testId, Long teacherId) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));
        if (!test.teacherId().equals(teacherId)) {
            throw new ForbiddenException("Not your test");
        }
        return buildQuestions(testId, true);
    }

    public List<TestQuestionDto> getForStudent(Long testId) {
        testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));
        return buildQuestions(testId, false);
    }

    @Transactional
    public AttemptResponse submitAttempt(Long testId, Long studentId, List<AnswerInput> answers) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));

        // Правило 1: после закрытия теста сдавать нельзя
        if (test.status() == TestStatus.CLOSED) {
            throw new ConflictException("Test is closed");
        }

        // Правило 2: одна попытка на ученика
        if (attemptRepository.exists(testId, studentId)) {
            throw new ConflictException("Attempt already exists");
        }

        List<QuestionEntity> questions = questionRepository.findByTestId(testId);
        Map<Long, List<OptionEntity>> options = questionRepository.optionsByTestId(testId);

        if (questions.isEmpty()) {
            throw new BadRequestException("Test has no questions");
        }
        if (answers == null || answers.isEmpty()) {
            throw new BadRequestException("Answers are required");
        }

        Set<Long> validQuestionIds = questions.stream()
                .map(QuestionEntity::id)
                .collect(Collectors.toSet());

        Map<Long, Long> answerMap = new HashMap<>();
        for (AnswerInput a : answers) {
            if (a.questionId() == null || a.optionId() == null) {
                throw new BadRequestException("questionId and optionId are required");
            }
            if (!validQuestionIds.contains(a.questionId())) {
                throw new BadRequestException(
                        "Question " + a.questionId() + " does not belong to test " + testId
                );
            }
            if (answerMap.containsKey(a.questionId())) {
                throw new BadRequestException("Duplicate answer for question " + a.questionId());
            }
            boolean optionBelongs = options.getOrDefault(a.questionId(), List.of()).stream()
                    .anyMatch(o -> o.id().equals(a.optionId()));
            if (!optionBelongs) {
                throw new BadRequestException(
                        "Option " + a.optionId() + " does not belong to question " + a.questionId()
                );
            }
            answerMap.put(a.questionId(), a.optionId());
        }

        int score = 0;
        for (QuestionEntity q : questions) {
            Long chosenOptionId = answerMap.get(q.id());
            if (chosenOptionId == null) {
                continue;
            }
            OptionEntity chosen = options.getOrDefault(q.id(), List.of()).stream()
                    .filter(o -> o.id().equals(chosenOptionId))
                    .findFirst()
                    .orElseThrow(() -> new BadRequestException(
                            "Option " + chosenOptionId + " does not belong to question " + q.id()
                    ));
            if (chosen.correct()) {
                score++;
            }
        }

        long attemptId = attemptRepository.insertAttempt(testId, studentId, score, questions.size());
        for (QuestionEntity q : questions) {
            Long chosenOptionId = answerMap.get(q.id());
            if (chosenOptionId != null) {
                attemptRepository.insertAnswer(attemptId, q.id(), chosenOptionId);
            }
        }

        return new AttemptResponse(attemptId, score, questions.size());
    }

    @Transactional
    public void closeTest(Long testId, Long teacherId) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));
        if (!test.teacherId().equals(teacherId)) {
            throw new ForbiddenException("Only the test owner can close the test");
        }
        testRepository.close(testId);
    }

    public ResultsDto getResults(Long testId, Long teacherId) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));
        if (!test.teacherId().equals(teacherId)) {
            throw new ForbiddenException("Not your test");
        }

        List<QuestionEntity> questions = questionRepository.findByTestId(testId);
        Map<Long, List<OptionEntity>> options = questionRepository.optionsByTestId(testId);
        List<AttemptEntity> attempts = attemptRepository.findByTestId(testId);

        List<AttemptResult> results = new ArrayList<>();
        for (AttemptEntity attempt : attempts) {
            String studentName = userRepository.findById(attempt.studentId())
                    .map(User::username)
                    .orElse("unknown");

            Map<Long, Long> chosenByQuestion = attemptRepository.findByAttemptId(attempt.id())
                    .stream()
                    .collect(Collectors.toMap(AnswerEntity::questionId, AnswerEntity::optionId));

            List<WrongQuestion> wrong = new ArrayList<>();
            for (QuestionEntity q : questions) {
                Long chosenOptionId = chosenByQuestion.get(q.id());
                Long correctOptionId = options.getOrDefault(q.id(), List.of()).stream()
                        .filter(OptionEntity::correct)
                        .map(OptionEntity::id)
                        .findFirst()
                        .orElse(null);

                if (chosenOptionId == null || !chosenOptionId.equals(correctOptionId)) {
                    wrong.add(new WrongQuestion(q.id(), q.text(), chosenOptionId, correctOptionId));
                }
            }

            results.add(new AttemptResult(
                    attempt.id(),
                    studentName,
                    attempt.score(),
                    attempt.totalQuestions(),
                    attempt.submittedAt(),
                    wrong
            ));
        }

        return new ResultsDto(testId, test.title(), questions.size(), results);
    }

    private List<TestQuestionDto> buildQuestions(Long testId, boolean includeCorrect) {
        List<QuestionEntity> questions = questionRepository.findByTestId(testId);
        Map<Long, List<OptionEntity>> options = questionRepository.optionsByTestId(testId);

        return questions.stream().map(q -> new TestQuestionDto(
                q.id(),
                q.text(),
                options.getOrDefault(q.id(), List.of()).stream()
                        .map(o -> new OptionDto(
                                o.id(),
                                o.text(),
                                includeCorrect ? Boolean.valueOf(o.correct()) : null
                        ))
                        .toList()
        )).toList();
    }

    @Transactional
    public void deleteQuestion(Long testId, Long questionId, Long teacherId) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new NotFoundException("Test not found"));

        if (!test.teacherId().equals(teacherId)) {
            throw new ForbiddenException("Only the test owner can delete questions");
        }
        if (test.status() == TestStatus.CLOSED) {
            throw new ConflictException("Test is closed");
        }

        QuestionEntity question = questionRepository.findById(questionId)
                .orElseThrow(() -> new NotFoundException("Question not found"));

        if (!question.testId().equals(testId)) {
            throw new BadRequestException(
                    "Question " + questionId + " does not belong to test " + testId
            );
        }
        if (attemptRepository.hasAnyAttempts(testId)) {
            throw new ConflictException("Cannot delete question: test already has attempts");
        }

        questionRepository.deleteById(questionId);
    }

    public List<TestEntity> findByTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Title is required");
        }
        return testRepository.findByTitle(title);
    }
}