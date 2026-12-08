package com.sofka.bookstore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sofka.bookstore.dto.RegistrarDevolucionRequest;
import com.sofka.bookstore.dto.RegistrarPrestamoRequest;
import com.sofka.bookstore.model.Insumo;
import com.sofka.bookstore.model.Persona;
import com.sofka.bookstore.model.Prestamo;
import com.sofka.bookstore.repository.BibliotecaDataStore;
import com.sofka.bookstore.service.BibliotecaService;
import com.sofka.bookstore.service.ReglaNegocioException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas diseñadas para EVIDENCIAR los riesgos reales de violar los 4 pilares de la POO.
 * Aunque las pruebas funcionales E1-E13 pasan, el diseño permite corromper el dominio sin barreras.
 */
class ViolacionesPooEvidenciaTest {

	private static final String BIBLIOTECARIO = "PER-BIB-1";
	private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 12, 8, 9, 0, 0);

	private BibliotecaDataStore store;
	private BibliotecaService service;

	@BeforeEach
	void setUp() {
		store = new BibliotecaDataStore();
		store.reset();
		service = new BibliotecaService(store);
	}

	@Test
	@DisplayName("EVIDENCIA ENCAPSULAMIENTO: Cualquier clase puede quitar la sanción manualmente y saltarse R1")
	void evidenciaViolacionEncapsulamiento_saltarseReglaR1() {
		// 1. El externo genera una multa pendiente y queda sancionado
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME)
		);
		service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-DVD-1", prestamo.fechaLimite.plusDays(2))
		);
		Persona externo = store.personas.get("PER-EXT-1");
		assertTrue(externo.sancionada);

		// 2. Al ser 'sancionada' pública, cualquier módulo puede mutarla sin pagar la multa
		externo.sancionada = false;

		// 3. Resultado catastrófico: la persona tiene multas PENDIENTES pero el sistema le permite pedir otro préstamo
		Prestamo prestamoIndebido = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-LIB-1", BASE_TIME.plusDays(5))
		);
		assertEquals("ACTIVO", prestamoIndebido.estado);
		assertEquals("PENDIENTE", store.multas.getFirst().estado);
	}

	@Test
	@DisplayName("EVIDENCIA ENCAPSULAMIENTO: Mutar estado del insumo permite prestarlo dos veces rompiendo R6")
	void evidenciaViolacionEncapsulamiento_doblePrestamo() {
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-1", BASE_TIME));

		// Mutación directa sobre campo público 'estado'
		Insumo libro = store.insumos.get("INS-LIB-1");
		libro.estado = "DISPONIBLE";

		// Ahora el mismo libro queda con 2 préstamos ACTIVOS al mismo tiempo
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-PRO-1", "INS-LIB-1", BASE_TIME.plusHours(1)));

		long prestamosActivosDelMismoLibro = store.prestamos.stream()
				.filter(p -> "INS-LIB-1".equals(p.insumoCodigo) && "ACTIVO".equals(p.estado))
				.count();
		assertEquals(2L, prestamosActivosDelMismoLibro);
	}

	@Test
	@DisplayName("EVIDENCIA HERENCIA: Insumo plano ('Saco de Atributos') permite estados absurdos sin error de compilación")
	void evidenciaViolacionHerencia_insumoIncoherente() {
		// Un "LIBRO" sin autor, pero con duración de DVD y especificaciones de Computadora
		Insumo libroCorrupto = new Insumo(
				"INS-BAD-1",
				"Libro Mutante",
				"SEDE-CENTRAL",
				"DISPONIBLE",
				"LIBRO",
				null,
				null,
				120,
				"64GB RAM"
		);

		assertEquals("LIBRO", libroCorrupto.tipo);
		assertNull(libroCorrupto.autor);
		assertEquals("64GB RAM", libroCorrupto.especificaciones);
	}

	@Test
	@DisplayName("EVIDENCIA HERENCIA: Bibliotecario expone atributos de prestatario que no le corresponden")
	void evidenciaViolacionHerencia_bibliotecarioConCupos() {
		Persona bibliotecario = store.personas.get(BIBLIOTECARIO);
		bibliotecario.prestamosActivos.add("INS-LIB-1");
		bibliotecario.sancionada = true;

		assertFalse(bibliotecario.prestamosActivos.isEmpty());
		assertTrue(bibliotecario.sancionada);
	}

	@Test
	@DisplayName("EVIDENCIA POLIMORFISMO: Agregar un nuevo tipo ('AUDIOLIBRO') rompe múltiples if/else en tiempo de ejecución")
	void evidenciaViolacionPolimorfismo_nuevoTipoNoSoportadoEnRuntime() {
		Insumo audiolibro = new Insumo(
				"INS-AUD-1",
				"Clean Code Audio",
				"SEDE-CENTRAL",
				"DISPONIBLE",
				"AUDIOLIBRO",
				"Robert C. Martin",
				null,
				480,
				null
		);
		Persona estudiante = store.personas.get("PER-EST-1");

		// El compilador no obliga a implementar ningún contrato; falla recién en runtime en cada método con if/else
		assertThrows(
				ReglaNegocioException.class,
				() -> service.calcularFechaLimite(estudiante, audiolibro, BASE_TIME)
		);
		assertThrows(
				ReglaNegocioException.class,
				() -> service.calcularMontoMulta(estudiante, audiolibro, 2)
		);
	}
}
