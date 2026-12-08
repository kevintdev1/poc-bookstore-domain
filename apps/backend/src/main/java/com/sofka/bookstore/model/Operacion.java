package com.sofka.bookstore.model;

import java.time.LocalDateTime;

// [VIOLACION-POO: ENCAPSULAMIENTO] Todos los atributos son públicos y mutables.
// [VIOLACION-POO: HERENCIA] Una sola clase plana representa PRESTAMO, DEVOLUCION, MULTA y APORTE
// mezclando campos opcionales que quedan en null según el tipo de operación.
public class Operacion {
	public String id;
	public String tipo; // "PRESTAMO" | "DEVOLUCION" | "MULTA" | "APORTE"
	public LocalDateTime fecha;
	public String bibliotecarioId;
	public String personaId;
	public String insumoCodigo;
	public String sedeId;
	public String detalle;

	public Operacion() {
	}

	public Operacion(
			String id,
			String tipo,
			LocalDateTime fecha,
			String bibliotecarioId,
			String personaId,
			String insumoCodigo,
			String sedeId,
			String detalle
	) {
		this.id = id;
		this.tipo = tipo;
		this.fecha = fecha;
		this.bibliotecarioId = bibliotecarioId;
		this.personaId = personaId;
		this.insumoCodigo = insumoCodigo;
		this.sedeId = sedeId;
		this.detalle = detalle;
	}
}
