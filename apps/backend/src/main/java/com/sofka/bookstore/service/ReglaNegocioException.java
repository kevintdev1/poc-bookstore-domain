package com.sofka.bookstore.service;

import org.springframework.http.HttpStatus;

public class ReglaNegocioException extends RuntimeException {

	private final HttpStatus status;
	private final String rule;

	public ReglaNegocioException(HttpStatus status, String rule, String message) {
		super(message);
		this.status = status;
		this.rule = rule;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public String getRule() {
		return rule;
	}
}
