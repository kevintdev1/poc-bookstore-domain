package com.sofka.bookstore.dto;

import java.time.LocalDateTime;

public record RegistrarDevolucionRequest(
		String bibliotecarioId,
		String insumoCodigo,
		LocalDateTime fechaDevolucion
) {
}
