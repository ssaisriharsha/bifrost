package io.ssaisriharsha.bifrost;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class ExceptionResolver {
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<Map<String, Object>> handleTooManyRequestsException(Exception e) {
        Map<String, Object> resMap = new HashMap<>();
        resMap.put(BifrostConstants.ResponseFields.STATUS, HttpStatus.TOO_MANY_REQUESTS.value());
        resMap.put(BifrostConstants.ResponseFields.MESSAGE, e.getMessage());
        return ResponseEntity.status(429).body(resMap);
    }
}
