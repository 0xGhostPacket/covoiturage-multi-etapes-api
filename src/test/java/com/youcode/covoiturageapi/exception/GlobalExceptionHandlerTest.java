package com.youcode.covoiturageapi.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("Should handle ResourceNotFoundException and return 404 ProblemDetail")
    void handleResourceNotFound_ShouldReturn404() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Entity not found");

        ProblemDetail problem = exceptionHandler.handleResourceNotFound(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getTitle()).isEqualTo("Ressource non trouvée");
        assertThat(problem.getDetail()).isEqualTo("Entity not found");
        assertThat(problem.getProperties()).containsKey("timestamp");
    }

    @Test
    @DisplayName("Should handle ForbiddenActionException and return 403 ProblemDetail")
    void handleForbiddenAction_ShouldReturn403() {
        ForbiddenActionException ex = new ForbiddenActionException("Action forbidden");

        ProblemDetail problem = exceptionHandler.handleForbiddenAction(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Action interdite");
        assertThat(problem.getDetail()).isEqualTo("Action forbidden");
        assertThat(problem.getProperties()).containsKey("timestamp");
    }

    @Test
    @DisplayName("Should handle BusinessRuleException and return 409 ProblemDetail")
    void handleBusinessRule_ShouldReturn409() {
        BusinessRuleException ex = new BusinessRuleException("Rule broken");

        ProblemDetail problem = exceptionHandler.handleBusinessRule(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getTitle()).isEqualTo("Règle métier non respectée");
        assertThat(problem.getDetail()).isEqualTo("Rule broken");
        assertThat(problem.getProperties()).containsKey("timestamp");
    }

    @Test
    @DisplayName("Should handle MethodArgumentNotValidException and return 400 ProblemDetail with field errors")
    void handleValidationErrors_ShouldReturn400() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError1 = new FieldError("dto", "email", "must be valid email");
        FieldError fieldError2 = new FieldError("dto", "nom", "must not be blank");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError1, fieldError2));

        ProblemDetail problem = exceptionHandler.handleValidationErrors(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Erreur de validation");
        assertThat(problem.getDetail()).contains("email: must be valid email", "nom: must not be blank");
        assertThat(problem.getProperties()).containsKey("timestamp");
    }

    @Test
    @DisplayName("Should handle general Exception and return 500 ProblemDetail")
    void handleGeneralException_ShouldReturn500() {
        Exception ex = new RuntimeException("Unexpected error");

        ProblemDetail problem = exceptionHandler.handleGeneralException(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getTitle()).isEqualTo("Erreur interne.");
        assertThat(problem.getDetail()).isEqualTo("Unexpected error");
        assertThat(problem.getProperties()).containsKey("timestamp");
    }

    @Test
    @DisplayName("Should handle general Exception with null message and return default detail")
    void handleGeneralException_WhenMessageNull_ShouldReturnDefaultDetail() {
        Exception ex = new NullPointerException();

        ProblemDetail problem = exceptionHandler.handleGeneralException(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getDetail()).isEqualTo("Une erreur interne inattendue est survenue");
    }
}
