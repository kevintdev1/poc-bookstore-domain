package com.sofka.bookstore.model;

import java.time.LocalDateTime;

// [VIOLACION-POO: ENCAPSULAMIENTO] Monto y estado ("PENDIENTE"/"PAGADA") expuestos públicamente sin control.
public class Multa {
	public String id;
	public String personaId;
	public String prestamoId;
	public String insumoCodigo;
	public long unidadesRetraso;
	public String unidadTiempo; // "DIAS" | "HORAS"
	public double monto;
	public String estado; // "PENDIENTE" | "PAGADA"
	public LocalDateTime fechaGeneracion;
	public LocalDateTime fechaPago;

	public Multa() {
	}

	public Multa(
			String id,
			String personaId,
			String prestamoId,
			String insumoCodigo,
			long unidadesRetraso,
			String unidadTiempo,
			double monto,
			String estado,
			LocalDateTime fechaGeneracion,
			LocalDateTime fechaPago
	) {
		this.id = id;
		this.personaId = personaId;
		this.prestamoId = prestamoId;
		this.insumoCodigo = insumoCodigo;
		this.unidadesRetraso = unidadesRetraso;
		this.unidadTiempo = unidadTiempo;
		this.monto = monto;
		this.estado = estado;
		this.fechaGeneracion = fechaGeneracion;
		this.fechaPago = fechaPago;
	}
}
