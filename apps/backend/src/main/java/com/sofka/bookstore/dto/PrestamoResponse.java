package com.sofka.bookstore.dto;

import com.sofka.bookstore.model.Prestamo;
import java.time.LocalDateTime;

public record PrestamoResponse(
		String id,
		String personaId,
		String insumoCodigo,
		String bibliotecarioId,
		LocalDateTime fechaPrestamo,
		LocalDateTime fechaLimite,
		LocalDateTime fechaDevolucion,
		String estado,
		boolean retrasado
) {
	public static PrestamoResponse from(Prestamo prestamo, LocalDateTime referencia) {
		boolean retrasado = "ACTIVO".equals(prestamo.estado)
				&& prestamo.fechaLimite != null
				&& referencia.isAfter(prestamo.fechaLimite);
		return new PrestamoResponse(
				prestamo.id,
				prestamo.personaId,
				prestamo.insumoCodigo,
				prestamo.bibliotecarioId,
				prestamo.fechaPrestamo,
				prestamo.fechaLimite,
				prestamo.fechaDevolucion,
				prestamo.estado,
				retrasado
		);
	}
}
