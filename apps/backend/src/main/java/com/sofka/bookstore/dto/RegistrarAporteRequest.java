package com.sofka.bookstore.dto;

public record RegistrarAporteRequest(
		String bibliotecarioId,
		String personaId,
		String sedeId,
		String codigo,
		String titulo,
		String tipo,
		String autor,
		String edicion,
		Integer duracionMinutos,
		String especificaciones
) {
}
