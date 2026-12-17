package pl.rokitowski.minibank.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pl.rokitowski.minibank.account.AccountNotFoundException;
import pl.rokitowski.minibank.account.InsufficientFundsException;
import pl.rokitowski.minibank.account.InvalidAmountException;
import pl.rokitowski.minibank.account.InvalidCurrencyException;
import pl.rokitowski.minibank.auth.InvalidCredentialsException;
import pl.rokitowski.minibank.transfer.DifferentCurrencyException;
import pl.rokitowski.minibank.transfer.ExistingIdempotencyKeyException;
import pl.rokitowski.minibank.transfer.SameAccountException;
import pl.rokitowski.minibank.user.EmailAlreadyExistsException;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private ProblemDetail problem(HttpStatus status, String detail, ErrorCode code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.name());
        return problem;
    }

    @ExceptionHandler(AccountNotFoundException.class)
    public ProblemDetail handleAccountNotFound(AccountNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, e.getMessage(), ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @ExceptionHandler(InvalidCurrencyException.class)
    public ProblemDetail handleInvalidCurrency(InvalidCurrencyException e) {
        return problem(HttpStatus.BAD_REQUEST, e.getMessage(), ErrorCode.INVALID_CURRENCY);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        Map<String, String> errors = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }

        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation Failed", ErrorCode.VALIDATION_FAILED);
        problem.setProperty("errors", errors);

        return ResponseEntity.of(problem).build();
    }

    @ExceptionHandler(InvalidAmountException.class)
    public ProblemDetail handleInvalidAmount(InvalidAmountException e) {
        return problem(HttpStatus.BAD_REQUEST, e.getMessage(), ErrorCode.INVALID_AMOUNT);
    }

    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail handleInsufficientFunds(InsufficientFundsException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage(), ErrorCode.INSUFFICIENT_FUNDS);
    }

    @ExceptionHandler(SameAccountException.class)
    public ProblemDetail handleSameAccount(SameAccountException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage(), ErrorCode.SAME_ACCOUNT);
    }

    @ExceptionHandler(DifferentCurrencyException.class)
    public ProblemDetail handleDifferentCurrency(DifferentCurrencyException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage(), ErrorCode.CURRENCY_MISMATCH);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleConcurrentModification(ObjectOptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT,
                "This account was modified by another operation. Please try again.",
                ErrorCode.CONCURRENT_MODIFICATION);
    }

    @ExceptionHandler(ExistingIdempotencyKeyException.class)
    public ProblemDetail handleExistingIdempotencyKey(ExistingIdempotencyKeyException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage(), ErrorCode.IDEMPOTENCY_KEY_REUSED);
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ProblemDetail handleLockTimeout(PessimisticLockingFailureException e) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "The account is busy. Please try again.", ErrorCode.ACCOUNT_BUSY);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexcpected(Exception e) {
        log.error("Unexpected error", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error occured", ErrorCode.INTERNAL_ERROR);
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ProblemDetail handleExistingEmail(EmailAlreadyExistsException e) {
        return problem(HttpStatus.CONFLICT, "User with this email already exists", ErrorCode.EMAIL_ALREADY_EXISTS);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException e){
        return problem(HttpStatus.UNAUTHORIZED, "Wrong credentials", ErrorCode.INVALID_CREDENTIALS);
    }
}