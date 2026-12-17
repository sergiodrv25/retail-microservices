package com.sergiodelrey.retail.inventory.api;

import com.sergiodelrey.retail.inventory.domain.StockItemNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(StockItemNotFoundException.class)
    public ProblemDetail handleStockItemNotFound(StockItemNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("SKU not found");
        return problem;
    }
}
