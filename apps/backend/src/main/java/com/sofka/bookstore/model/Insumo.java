package com.sofka.bookstore.model;

// [VIOLACION-POO: ENCAPSULAMIENTO] El estado ("DISPONIBLE"/"PRESTADO") es público y mutable libremente,
// rompiendo las transiciones controladas y permitiendo violar R6 desde cualquier parte del código.
// [VIOLACION-POO: HERENCIA] Antipatrón "Saco de Atributos": en lugar de una jerarquía o subtipos por insumo,
// todos los campos específicos conviven en una misma clase dejando 3 de 4 campos en null permanentemente.
public class Insumo {
	public String codigo;
	public String titulo;
	public String sedeId;
	public String estado; // "DISPONIBLE" | "PRESTADO"
	public String tipo;   // "LIBRO" | "REVISTA" | "DVD" | "COMPUTADORA"

	// Datos propios mezclados (solo uno aplica según 'tipo', los demás quedan en null)
	public String autor;
	public String edicion;
	public Integer duracionMinutos;
	public String especificaciones;

	public Insumo() {
	}

	public Insumo(
			String codigo,
			String titulo,
			String sedeId,
			String estado,
			String tipo,
			String autor,
			String edicion,
			Integer duracionMinutos,
			String especificaciones
	) {
		this.codigo = codigo;
		this.titulo = titulo;
		this.sedeId = sedeId;
		this.estado = estado;
		this.tipo = tipo;
		this.autor = autor;
		this.edicion = edicion;
		this.duracionMinutos = duracionMinutos;
		this.especificaciones = especificaciones;
	}
}
