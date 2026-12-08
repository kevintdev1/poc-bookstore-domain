package com.sofka.bookstore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sofka.bookstore.dto.RegistrarAporteRequest;
import com.sofka.bookstore.dto.RegistrarDevolucionRequest;
import com.sofka.bookstore.dto.RegistrarPrestamoRequest;
import com.sofka.bookstore.model.Insumo;
import com.sofka.bookstore.model.Persona;
import com.sofka.bookstore.model.Prestamo;
import com.sofka.bookstore.repository.BibliotecaDataStore;
import com.sofka.bookstore.service.BibliotecaService;
import com.sofka.bookstore.service.ReglaNegocioException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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

	@Test
	@DisplayName("EVIDENCIA ENCAPSULAMIENTO: Añadir 4 ids directamente a persona.prestamosActivos rompe R2 sin impedimento")
	void evidenciaViolacionEncapsulamiento_saltarseReglaR2CuatroPrestamos() {
		Persona estudiante = store.personas.get("PER-EST-1");

		// Al ser 'prestamosActivos' una lista pública mutable, cualquier clase puede exceder el tope de R2 (máximo 3)
		estudiante.prestamosActivos.add("INS-LIB-1");
		estudiante.prestamosActivos.add("INS-LIB-2");
		estudiante.prestamosActivos.add("INS-REV-1");
		estudiante.prestamosActivos.add("INS-DVD-1");

		assertEquals(4, estudiante.prestamosActivos.size());
		assertTrue(estudiante.prestamosActivos.size() > 3);
		assertTrue(store.prestamos.isEmpty());
	}

	@Test
	@DisplayName("EVIDENCIA ENCAPSULAMIENTO: Cambiar insumo.estado a PRESTADO sin crear Prestamo deja incoherencia entre insumo y préstamos")
	void evidenciaViolacionEncapsulamiento_insumoPrestadoSinRegistroDePrestamo() {
		Insumo libro = store.insumos.get("INS-LIB-1");

		// Mutación directa sin pasar por registrarPrestamo
		libro.estado = "PRESTADO";

		// El insumo figura prestado pero no existe ningún Prestamo asociado en el repositorio
		assertEquals("PRESTADO", libro.estado);
		assertTrue(store.prestamos.isEmpty());

		// El insumo queda atrapado: no se puede prestar (R6) ni devolver (R3)
		ReglaNegocioException exPrestamo = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-1", BASE_TIME))
		);
		assertEquals("R6", exPrestamo.getRule());

		ReglaNegocioException exDevolucion = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarDevolucion(new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-LIB-1", BASE_TIME.plusDays(1)))
		);
		assertEquals("R3", exDevolucion.getRule());
	}

	@Test
	@DisplayName("EVIDENCIA ENCAPSULAMIENTO: Devolver un insumo a mano con retraso omite la generación de multa y sanción")
	void evidenciaViolacionEncapsulamiento_devolucionManualSinMultaPorRetraso() {
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME)
		);
		Insumo dvd = store.insumos.get("INS-DVD-1");
		Persona externo = store.personas.get("PER-EXT-1");

		// Confirmar que la fecha de devolución simulada sí implica retraso real (3 días tarde)
		LocalDateTime devolucionTardia = prestamo.fechaLimite.plusDays(3);
		assertEquals(3L, service.calcularUnidadesRetraso(dvd, prestamo.fechaLimite, devolucionTardia));

		// Devolución manual mutando campos públicos sin pasar por registrarDevolucion
		dvd.estado = "DISPONIBLE";
		externo.prestamosActivos.remove("INS-DVD-1");

		// Resultado: el insumo vuelve a estar disponible pero NO se generó multa ni sanción (y el préstamo quedó ACTIVO)
		assertEquals("DISPONIBLE", dvd.estado);
		assertFalse(externo.prestamosActivos.contains("INS-DVD-1"));
		assertTrue(store.multas.isEmpty());
		assertFalse(externo.sancionada);
		assertEquals("ACTIVO", prestamo.estado);
	}

	@Test
	@DisplayName("EVIDENCIA ENCAPSULAMIENTO: Mutación parcial desincroniza Insumo.estado, Prestamo.estado, Persona.prestamosActivos y Persona.sancionada (M3)")
	void evidenciaViolacionEncapsulamiento_desincronizacionCuatroEstadosM3() {
		// 1. Préstamo activo sobre INS-DVD-1 para PER-EXT-1
		Prestamo prestamoActivo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME)
		);
		// 2. Segundo préstamo que se devuelve tarde para generar multa PENDIENTE y sanción real
		Prestamo prestamoConRetraso = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-REV-1", BASE_TIME)
		);
		service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-REV-1", prestamoConRetraso.fechaLimite.plusDays(1))
		);

		Insumo dvd = store.insumos.get("INS-DVD-1");
		Persona externo = store.personas.get("PER-EXT-1");
		assertTrue(externo.sancionada);

		// 3. Mutaciones directas parciales (simulan un bug de mantenimiento en otro servicio/job)
		dvd.estado = "DISPONIBLE";      // Olvida cerrar Prestamo y limpiar Persona.prestamosActivos
		externo.sancionada = false;     // Olvida validar si existen multas PENDIENTE

		// 4. Los cuatro puntos de estado quedan completamente desincronizados entre sí
		assertEquals("DISPONIBLE", dvd.estado);
		assertEquals("ACTIVO", prestamoActivo.estado);
		assertTrue(externo.prestamosActivos.contains("INS-DVD-1"));
		assertFalse(externo.sancionada);
		assertTrue(store.multas.stream().anyMatch(m -> "PER-EXT-1".equals(m.personaId) && "PENDIENTE".equals(m.estado)));
	}

	@Test
	@DisplayName("EVIDENCIA POLIMORFISMO: Perfil 'EGRESADO' no falla en calcularMontoMulta y cobra en silencio con factor 1.0 (M2)")
	void evidenciaViolacionPolimorfismo_egresadoCobraEnSilencioEnMultaM2() {
		Persona egresado = new Persona("PER-EGR-1", "Luis Vargas", "SEDE-CENTRAL", "EGRESADO");
		Insumo dvd = store.insumos.get("INS-DVD-1"); // Tarifa DVD = $2.000 por día

		// calcularMontoMulta NO lanza excepción: cae silenciosamente en el 'else { factorMulta = 1.0; }'
		double monto = service.calcularMontoMulta(egresado, dvd, 2L);

		// 2 días de retraso * $2.000 (DVD) * 1.0 (factor por defecto silencioso) = $4.000
		assertEquals(4000.0, monto);
	}

	@Test
	@DisplayName("EVIDENCIA POLIMORFISMO: Añadir nuevos tipos ('AUDIOLIBRO' y 'EGRESADO') obliga a tocar múltiples sitios dispersos")
	void evidenciaViolacionPolimorfismo_agregarTipoImpactaMultiplesSitios() {
		Insumo audiolibro = new Insumo(
				"INS-AUD-2",
				"Effective Java Audio",
				"SEDE-CENTRAL",
				"DISPONIBLE",
				"AUDIOLIBRO",
				"Joshua Bloch",
				null,
				360,
				null
		);
		Persona egresado = new Persona("PER-EGR-2", "María López", "SEDE-CENTRAL", "EGRESADO");
		store.insumos.put(audiolibro.codigo, audiolibro);
		store.personas.put(egresado.id, egresado);

		Persona estudiante = store.personas.get("PER-EST-1");
		Insumo libro = store.insumos.get("INS-LIB-1");
		List<String> sitiosAfectados = new ArrayList<>();

		// Sitios afectados por nuevo insumo AUDIOLIBRO:
		// 1. registrarAporte (if/else sobre tipo de insumo)
		try {
			service.registrarAporte(new RegistrarAporteRequest(
					BIBLIOTECARIO, "PER-PRO-1", "SEDE-CENTRAL", "INS-AUD-NEW",
					"Nuevo Audiolibro", "AUDIOLIBRO", "Autor", null, 300, null
			));
		} catch (ReglaNegocioException ex) {
			sitiosAfectados.add("registrarAporte[insumo]");
		}

		// 2. calcularFechaLimite (if/else sobre insumo.tipo)
		try {
			service.calcularFechaLimite(estudiante, audiolibro, BASE_TIME);
		} catch (ReglaNegocioException ex) {
			sitiosAfectados.add("calcularFechaLimite[insumo]");
		}

		// 3. calcularMontoMulta (if/else sobre insumo.tipo)
		try {
			service.calcularMontoMulta(estudiante, audiolibro, 2L);
		} catch (ReglaNegocioException ex) {
			sitiosAfectados.add("calcularMontoMulta[insumo]");
		}

		// 4. registrarPrestamo (depende de calcularFechaLimite y reglas por insumo.tipo)
		try {
			service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-AUD-2", BASE_TIME));
		} catch (ReglaNegocioException ex) {
			sitiosAfectados.add("registrarPrestamo[insumo]");
		}

		// Sitios afectados por nuevo perfil EGRESADO:
		// 5. registrarAporte (if sobre persona.tipo para R4)
		try {
			service.registrarAporte(new RegistrarAporteRequest(
					BIBLIOTECARIO, "PER-EGR-2", "SEDE-CENTRAL", "INS-LIB-EGR",
					"Libro Donado", "LIBRO", "Autor", null, null, null
			));
		} catch (ReglaNegocioException ex) {
			sitiosAfectados.add("registrarAporte[persona]");
		}

		// 6. calcularFechaLimite (if/else sobre persona.tipo)
		try {
			service.calcularFechaLimite(egresado, libro, BASE_TIME);
		} catch (ReglaNegocioException ex) {
			sitiosAfectados.add("calcularFechaLimite[persona]");
		}

		// 7. calcularMontoMulta (else silencioso con factor 1.0 sobre persona.tipo)
		double montoSilencioso = service.calcularMontoMulta(egresado, libro, 2L);
		if (montoSilencioso == 2000.0) {
			sitiosAfectados.add("calcularMontoMulta[persona-else-silencioso]");
		}

		assertEquals(
				List.of(
						"registrarAporte[insumo]",
						"calcularFechaLimite[insumo]",
						"calcularMontoMulta[insumo]",
						"registrarPrestamo[insumo]",
						"registrarAporte[persona]",
						"calcularFechaLimite[persona]",
						"calcularMontoMulta[persona-else-silencioso]"
				),
				sitiosAfectados
		);
		assertEquals(7, sitiosAfectados.size());
	}
}
