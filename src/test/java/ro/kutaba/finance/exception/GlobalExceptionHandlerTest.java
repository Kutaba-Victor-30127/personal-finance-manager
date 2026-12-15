package ro.kutaba.finance.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;

/**
 * Cases that are hard to trigger through HTTP (a race between two requests, a real bug),
 * tested by calling the handler directly.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void constraintViolationBecomesConflictWithoutDatabaseDetails() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "could not execute statement",
                new SQLException("duplicate key value violates unique constraint \"users_username_key\""));

        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Request conflicts with existing data", response.getBody().message());
    }

    @Test
    void unexpectedErrorBecomes500WithoutInternalDetails() {
        RuntimeException bug = new IllegalStateException("SELECT * FROM users failed at line 42");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(bug);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected error occurred", response.getBody().message());
        assertFalse(response.getBody().message().contains("SELECT"));
    }

    @Test
    void springMvcErrorsKeepTheirOwnStatus() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUnexpected(new HttpRequestMethodNotSupportedException("PATCH"));

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals("Method Not Allowed", response.getBody().message());
    }
}
