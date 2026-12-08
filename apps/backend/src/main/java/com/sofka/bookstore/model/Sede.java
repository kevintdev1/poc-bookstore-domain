package com.sofka.bookstore.model;

// [VIOLACION-POO: ENCAPSULAMIENTO] Todos los atributos son públicos y mutables sin validación.
public class Sede {
	public String id;
	public String nombre;
	public String direccion;

	public Sede() {
	}

	public Sede(String id, String nombre, String direccion) {
		this.id = id;
		this.nombre = nombre;
		this.direccion = direccion;
	}
}
