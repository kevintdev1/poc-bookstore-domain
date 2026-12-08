package com.sofka.bookstore.dto;

import java.time.LocalDateTime;

public record RegistrarPrestamoRequest(
		String bibliotecarioId,
		String personaId,
		String insumoCodigo,
		LocalDateTime fechaPrestamo
) {
}
