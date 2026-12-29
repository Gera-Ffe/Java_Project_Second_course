package Project.Tests_application.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

public class Dtos {

    public record CreateTestRequest(String title) {
    }

    public record OptionInput(String text, boolean correct) {
    }

    public record AddQuestionRequest(String text, List<OptionInput> options) {
    }

    public record AnswerInput(Long questionId, Long optionId) {
    }

    public record SubmitRequest(List<AnswerInput> answers) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record OptionDto(Long id, String text, Boolean correct) {
    }

    public record TestQuestionDto(Long id, String text, List<OptionDto> options) {
    }

    public record AttemptResponse(Long attemptId, int score, int total) {
    }

    public record WrongQuestion(Long questionId, String text, Long chosenOptionId, Long correctOptionId) {
    }

    public record AttemptResult(
            Long attemptId,
            String student,
            int score,
            int total,
            LocalDateTime submittedAt,
            List<WrongQuestion> wrongQuestions
    ) {
    }

    public record ResultsDto(Long testId, String title, int totalQuestions, List<AttemptResult> results) {
    }
}