package pl.rokitowski.minibank.common;

import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pl.rokitowski.minibank.account.AccountNotFoundException;
import pl.rokitowski.minibank.account.InsufficientFundsException;
import pl.rokitowski.minibank.account.InvalidAmountException;
import pl.rokitowski.minibank.account.InvalidCurrencyException;
import pl.rokitowski.minibank.transfer.DifferentCurrencyException;
import pl.rokitowski.minibank.transfer.ExistingIdempotencyKeyException;
import pl.rokitowski.minibank.transfer.SameAccountException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(AccountNotFoundException.class)
  public ProblemDetail accountNotFoundException(AccountNotFoundException e) {
      return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(InvalidCurrencyException.class)
    public ProblemDetail invalidCurrencyException(InvalidCurrencyException e) {
      return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ProblemDetail handleValidationException(MethodArgumentNotValidException e) {
    Map<String, String> errors = new HashMap<>();

    for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
      errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
    }

    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation Failed");

    problem.setProperty("errors", errors);

    return problem;
  }

  @ExceptionHandler(InvalidAmountException.class)
  public ProblemDetail handleInvalidAmount(InvalidAmountException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler(InsufficientFundsException.class)
  public ProblemDetail handleInsufficientBalance(InsufficientFundsException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }

  @ExceptionHandler(SameAccountException.class)
  public ProblemDetail handleSameAccount(SameAccountException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }

  @ExceptionHandler(DifferentCurrencyException.class)
  public ProblemDetail handleDifferentCurrency(DifferentCurrencyException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }

  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  public ProblemDetail handleConcurrentModification(ObjectOptimisticLockingFailureException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "This account was modified by another operation. Please try again.");
  }

  @ExceptionHandler(ExistingIdempotencyKeyException.class)
  public ProblemDetail handleExistingIdempotencyKey(ExistingIdempotencyKeyException e){
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }

  @ExceptionHandler(PessimisticLockingFailureException.class)
  public ProblemDetail handleLockTimeout(PessimisticLockingFailureException e){
    return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "The account is busy. Please try again");
  }
}
