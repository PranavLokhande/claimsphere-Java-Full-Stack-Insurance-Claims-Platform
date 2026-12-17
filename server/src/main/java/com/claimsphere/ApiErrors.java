package com.claimsphere;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import java.util.*;
@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<Map<String,String>> expected(ResponseStatusException e){
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",Objects.toString(e.getReason(),"Request failed")));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,String>> validation(MethodArgumentNotValidException e){
        var first=e.getBindingResult().getFieldErrors().getFirst();
        return ResponseEntity.badRequest().body(Map.of("message",first.getField()+": "+first.getDefaultMessage()));
    }
    @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<Map<String,String>> tooLarge(){return ResponseEntity.status(413).body(Map.of("message","Maximum file size is 5 MB"));}
    @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<Map<String,String>> conflict(){return ResponseEntity.status(409).body(Map.of("message","Conflicting or duplicate record"));}
}
