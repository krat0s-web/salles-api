package fr.hemissi.salles.web;

import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

public final class Errors {
    private Errors() {}

    public static class NotFound extends RuntimeException {
        public NotFound(String message) { super(message); }
    }

    public static class Conflict extends RuntimeException {
        public Conflict(String message) { super(message); }
    }

    public static class Invalid extends RuntimeException {
        public Invalid(String message) { super(message); }
    }

    /** Erreurs au format RFC 9457 (application/problem+json). */
    @RestControllerAdvice
    public static class Handler {
        @ExceptionHandler(NotFound.class)
        ProblemDetail notFound(NotFound e) { return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage()); }

        @ExceptionHandler(Conflict.class)
        ProblemDetail conflict(Conflict e) { return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage()); }

        @ExceptionHandler(Invalid.class)
        ProblemDetail invalid(Invalid e) { return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()); }

        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        ProblemDetail badParam(MethodArgumentTypeMismatchException e) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + e.getName());
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        ProblemDetail validation(MethodArgumentNotValidException e) {
            ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Données invalides");
            Map<String, String> fields = e.getBindingResult().getFieldErrors().stream()
                    .collect(Collectors.toMap(f -> f.getField(), f -> String.valueOf(f.getDefaultMessage()), (a, b) -> a));
            p.setProperty("errors", fields);
            return p;
        }
    }
}
