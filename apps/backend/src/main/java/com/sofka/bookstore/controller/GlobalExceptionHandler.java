package com.sofka.bookstore.controller;

import com.sofka.bookstore.dto.ApiErrorResponse;
import com.sofka.bookstore.service.ReglaNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ReglaNegocioException.class)
	public ResponseEntity<ApiErrorResponse> handleReglaNegocio(ReglaNegocioException ex) {
		return ResponseEntity.status(ex.getStatus())
				.body(new ApiErrorResponse(ex.getMessage(), ex.getRule()));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiErrorResponse> handleInvalidBody(HttpMessageNotReadableException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(new ApiErrorResponse("El cuerpo JSON de la petición es inválido o tiene un formato de fecha incorrecto.", "VALIDACION"));
	}
}
