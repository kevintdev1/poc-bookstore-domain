package com.sofka.bookstore.repository;

import com.sofka.bookstore.model.Insumo;
import com.sofka.bookstore.model.Multa;
import com.sofka.bookstore.model.Operacion;
import com.sofka.bookstore.model.Persona;
import com.sofka.bookstore.model.Prestamo;
import com.sofka.bookstore.model.Sede;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

// [VIOLACION-POO: ABSTRACCION] No existe interfaz de repositorio ni separación por agregado;
// los servicios y controladores conocen y manipulan directamente las estructuras de datos internas.
// [VIOLACION-POO: ENCAPSULAMIENTO] Todas las colecciones internas son campos públicos mutables.
@Component
public class BibliotecaDataStore {

	public Map<String, Sede> sedes = new LinkedHashMap<>();
	public Map<String, Persona> personas = new LinkedHashMap<>();
	public Map<String, Insumo> insumos = new LinkedHashMap<>();
	public List<Prestamo> prestamos = new ArrayList<>();
	public List<Multa> multas = new ArrayList<>();
	public List<Operacion> operaciones = new ArrayList<>();

	public int secuenciaPrestamo = 1;
	public int secuenciaMulta = 1;
	public int secuenciaOperacion = 1;

	@PostConstruct
	public void init() {
		reset();
	}

	public synchronized void reset() {
		sedes.clear();
		personas.clear();
		insumos.clear();
		prestamos.clear();
		multas.clear();
		operaciones.clear();
		secuenciaPrestamo = 1;
		secuenciaMulta = 1;
		secuenciaOperacion = 1;

		// Sedes
		sedes.put("SEDE-CENTRAL", new Sede("SEDE-CENTRAL", "Sede Central", "Av. Principal #100"));
		sedes.put("SEDE-NORTE", new Sede("SEDE-NORTE", "Sede Norte", "Calle 80 #45-20"));

		// Personas (los 5 perfiles del dominio)
		personas.put("PER-BIB-1", new Persona("PER-BIB-1", "Laura Gómez", "SEDE-CENTRAL", "BIBLIOTECARIO"));
		personas.put("PER-EST-1", new Persona("PER-EST-1", "Carlos Ruiz", "SEDE-CENTRAL", "ESTUDIANTE"));
		personas.put("PER-PRO-1", new Persona("PER-PRO-1", "Ana Martínez", "SEDE-CENTRAL", "PROFESOR"));
		personas.put("PER-INV-1", new Persona("PER-INV-1", "Dr. Mateo Silva", "SEDE-NORTE", "INVESTIGADOR"));
		personas.put("PER-EXT-1", new Persona("PER-EXT-1", "Jorge Pérez", "SEDE-CENTRAL", "EXTERNO"));
		personas.put("PER-EST-2", new Persona("PER-EST-2", "Sofía Castro", "SEDE-NORTE", "ESTUDIANTE"));

		// Insumos (los 4 tipos del dominio con campos nulos en lo que no corresponde)
		insumos.put("INS-LIB-1", new Insumo(
				"INS-LIB-1", "Design Patterns", "SEDE-CENTRAL", "DISPONIBLE", "LIBRO",
				"Gang of Four", null, null, null
		));
		insumos.put("INS-LIB-2", new Insumo(
				"INS-LIB-2", "Refactoring", "SEDE-CENTRAL", "DISPONIBLE", "LIBRO",
				"Martin Fowler", null, null, null
		));
		insumos.put("INS-LIB-3", new Insumo(
				"INS-LIB-3", "Effective Java", "SEDE-NORTE", "DISPONIBLE", "LIBRO",
				"Joshua Bloch", null, null, null
		));
		insumos.put("INS-REV-1", new Insumo(
				"INS-REV-1", "IEEE Software", "SEDE-CENTRAL", "DISPONIBLE", "REVISTA",
				null, "Vol. 43 No. 2", null, null
		));
		insumos.put("INS-DVD-1", new Insumo(
				"INS-DVD-1", "OOP Antipatterns Talk", "SEDE-CENTRAL", "DISPONIBLE", "DVD",
				null, null, 90, null
		));
		insumos.put("INS-COM-1", new Insumo(
				"INS-COM-1", "Workstation Lab Norte 01", "SEDE-NORTE", "DISPONIBLE", "COMPUTADORA",
				null, null, null, "32GB RAM / 1TB SSD / Linux"
		));
		insumos.put("INS-COM-2", new Insumo(
				"INS-COM-2", "Workstation Central 01", "SEDE-CENTRAL", "DISPONIBLE", "COMPUTADORA",
				null, null, null, "16GB RAM / 512GB SSD / Ubuntu"
		));
	}
}
