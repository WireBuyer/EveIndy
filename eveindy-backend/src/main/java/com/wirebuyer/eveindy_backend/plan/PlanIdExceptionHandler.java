package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.bom.BomController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.UUID;

@RestControllerAdvice(assignableTypes = {PlanController.class, BomController.class})
public class PlanIdExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Void> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        boolean invalidPlanId = "planId".equals(exception.getName())
                && UUID.class.equals(exception.getRequiredType());
        return ResponseEntity.status(invalidPlanId ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST).build();
    }
}
