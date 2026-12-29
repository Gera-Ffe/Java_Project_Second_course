package Project.Tests_application.question;

public record OptionEntity(Long id, Long questionId, String text, boolean correct, int orderNum) {
}