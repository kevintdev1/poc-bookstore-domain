package com.sofka.bookstore.model;

import java.util.ArrayList;
import java.util.List;

// [VIOLACION-POO: ENCAPSULAMIENTO] Campos públicos mutables; cualquier clase puede alterar
// 'sancionada' o 'prestamosActivos' saltándose las reglas de negocio R1, R2 y R5.
// [VIOLACION-POO: HERENCIA] Una sola clase plana representa los 5 perfiles de persona mediante un String 'tipo'.
// Como consecuencia, un BIBLIOTECARIO carga atributos como 'sancionada' y 'prestamosActivos' que no le corresponden.
public class Persona {
	public String id;
	public String nombre;
	public String sedeId;
	public String tipo; // "ESTUDIANTE" | "PROFESOR" | "INVESTIGADOR" | "EXTERNO" | "BIBLIOTECARIO"
	public boolean sancionada;
	public List<String> prestamosActivos = new ArrayList<>();

	public Persona() {
	}

	public Persona(String id, String nombre, String sedeId, String tipo) {
		this.id = id;
		this.nombre = nombre;
		this.sedeId = sedeId;
		this.tipo = tipo;
		this.sancionada = false;
		this.prestamosActivos = new ArrayList<>();
	}
}
