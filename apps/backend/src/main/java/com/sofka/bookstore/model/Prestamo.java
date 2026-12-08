package com.sofka.bookstore.model;

import java.time.LocalDateTime;

// [VIOLACION-POO: ENCAPSULAMIENTO] Entidad anémica con todos los campos públicos y sin invariantes
// para garantizar la transición ACTIVO -> DEVUELTO ni coherencia entre fechas.
public class Prestamo {
	public String id;
	public String personaId;
	public String insumoCodigo;
	public String bibliotecarioId;
	public LocalDateTime fechaPrestamo;
	public LocalDateTime fechaLimite;
	public LocalDateTime fechaDevolucion;
	public String estado; // "ACTIVO" | "DEVUELTO"

	public Prestamo() {
	}

	public Prestamo(
			String id,
			String personaId,
			String insumoCodigo,
			String bibliotecarioId,
			LocalDateTime fechaPrestamo,
			LocalDateTime fechaLimite,
			LocalDateTime fechaDevolucion,
			String estado
	) {
		this.id = id;
		this.personaId = personaId;
		this.insumoCodigo = insumoCodigo;
		this.bibliotecarioId = bibliotecarioId;
		this.fechaPrestamo = fechaPrestamo;
		this.fechaLimite = fechaLimite;
		this.fechaDevolucion = fechaDevolucion;
		this.estado = estado;
	}
}
