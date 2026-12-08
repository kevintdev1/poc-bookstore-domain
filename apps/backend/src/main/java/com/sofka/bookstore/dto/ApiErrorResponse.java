package com.sofka.bookstore.dto;

public record ApiErrorResponse(
		String message,
		String rule
) {
}
