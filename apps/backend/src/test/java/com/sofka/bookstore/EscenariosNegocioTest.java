package com.sofka.bookstore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sofka.bookstore.dto.AporteResponse;
import com.sofka.bookstore.dto.DevolucionResponse;
import com.sofka.bookstore.dto.PagarMultaRequest;
import com.sofka.bookstore.dto.PagarMultaResponse;
import com.sofka.bookstore.dto.RegistrarAporteRequest;
import com.sofka.bookstore.dto.RegistrarDevolucionRequest;
import com.sofka.bookstore.dto.RegistrarPrestamoRequest;
import com.sofka.bookstore.model.Prestamo;
import com.sofka.bookstore.repository.BibliotecaDataStore;
import com.sofka.bookstore.service.BibliotecaService;
import com.sofka.bookstore.service.ReglaNegocioException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EscenariosNegocioTest {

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
	@DisplayName("E1: Un Estudiante pide un libro disponible -> préstamo activo, libro prestado, fecha límite a 14 días")
	void e1_estudiantePideLibroDisponible() {
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-1", BASE_TIME)
		);

		assertEquals("ACTIVO", prestamo.estado);
		assertEquals(BASE_TIME.plusDays(14), prestamo.fechaLimite);
		assertEquals("PRESTADO", store.insumos.get("INS-LIB-1").estado);
		assertTrue(store.personas.get("PER-EST-1").prestamosActivos.contains("INS-LIB-1"));
	}

	@Test
	@DisplayName("E2: Un Profesor devuelve una revista a tiempo -> devolución sin multa, revista disponible")
	void e2_profesorDevuelveRevistaATiempo() {
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-PRO-1", "INS-REV-1", BASE_TIME)
		);
		// Profesor x2 sobre Revista 8 días = 16 días
		assertEquals(BASE_TIME.plusDays(16), prestamo.fechaLimite);

		DevolucionResponse devolucion = service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-REV-1", BASE_TIME.plusDays(10))
		);

		assertEquals("DEVUELTO", devolucion.prestamo().estado);
		assertEquals("DISPONIBLE", devolucion.insumo().estado);
		assertNull(devolucion.multaGenerada());
		assertFalse(devolucion.personaSancionada());
	}

	@Test
	@DisplayName("E3: Un Investigador toma una computadora -> fecha límite a 4 horas (excepción en computadora)")
	void e3_investigadorTomaComputadora() {
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-INV-1", "INS-COM-1", BASE_TIME)
		);

		assertEquals("ACTIVO", prestamo.estado);
		assertEquals(BASE_TIME.plusHours(4), prestamo.fechaLimite);
	}

	@Test
	@DisplayName("E4: Un Profesor aporta un DVD nuevo -> se crea un DVD disponible en la sede")
	void e4_profesorAportaDvdNuevo() {
		AporteResponse aporte = service.registrarAporte(new RegistrarAporteRequest(
				BIBLIOTECARIO,
				"PER-PRO-1",
				"SEDE-CENTRAL",
				"INS-DVD-99",
				"Documental POO",
				"DVD",
				null,
				null,
				110,
				null
		));

		assertEquals("INS-DVD-99", aporte.insumo().codigo);
		assertEquals("DISPONIBLE", aporte.insumo().estado);
		assertEquals("SEDE-CENTRAL", aporte.insumo().sedeId);
		assertEquals(110, aporte.insumo().duracionMinutos);
		assertNotNull(store.insumos.get("INS-DVD-99"));
	}

	@Test
	@DisplayName("E5 (R1): Una persona sancionada pide un libro -> rechazado")
	void e5_personaSancionadaPideLibroRechazado() {
		// Generar multa real por retraso para sancionar a PER-EXT-1
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME));
		service.registrarDevolucion(new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-DVD-1", BASE_TIME.plusDays(4)));

		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-LIB-1", BASE_TIME.plusDays(5)))
		);
		assertEquals("R1", ex.getRule());
	}

	@Test
	@DisplayName("E6 (R2): Una persona con 3 préstamos activos pide un cuarto insumo -> rechazado")
	void e6_personaConTresPrestamosPideCuartoRechazado() {
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-1", BASE_TIME));
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-2", BASE_TIME));
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-REV-1", BASE_TIME));

		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-DVD-1", BASE_TIME))
		);
		assertEquals("R2", ex.getRule());
	}

	@Test
	@DisplayName("E7 (R3): Se intenta devolver un DVD que nadie tiene prestado -> rechazado")
	void e7_devolverDvdSinPrestamoActivoRechazado() {
		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarDevolucion(new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-DVD-1", BASE_TIME))
		);
		assertEquals("R3", ex.getRule());
	}

	@Test
	@DisplayName("E8 (R4): Un Estudiante intenta hacer un aporte -> rechazado")
	void e8_estudianteIntentaAportarRechazado() {
		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarAporte(new RegistrarAporteRequest(
						BIBLIOTECARIO,
						"PER-EST-1",
						"SEDE-CENTRAL",
						"INS-LIB-88",
						"Libro No Permitido",
						"LIBRO",
						"Autor X",
						null,
						null,
						null
				))
		);
		assertEquals("R4", ex.getRule());
	}

	@Test
	@DisplayName("E9 (R5): Un Bibliotecario intenta tomar un libro prestado -> rechazado")
	void e9_bibliotecarioIntentaTomarLibroRechazado() {
		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, BIBLIOTECARIO, "INS-LIB-1", BASE_TIME))
		);
		assertEquals("R5", ex.getRule());
	}

	@Test
	@DisplayName("E10 (R6): Se intenta prestar un libro que ya está prestado -> rechazado")
	void e10_prestarLibroYaPrestadoRechazado() {
		service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-1", BASE_TIME));

		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-PRO-1", "INS-LIB-1", BASE_TIME))
		);
		assertEquals("R6", ex.getRule());
	}

	@Test
	@DisplayName("E11: Un Externo devuelve un DVD con 2 días de retraso -> multa de $8.000 pendiente y persona sancionada")
	void e11_externoDevuelveDvdConDosDiasRetraso() {
		// Externo (x0.5) sobre DVD (4 días) = fecha límite a 2 días
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME)
		);
		assertEquals(BASE_TIME.plusDays(2), prestamo.fechaLimite);

		// Devuelve 2 días después de la fecha límite
		DevolucionResponse devolucion = service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-DVD-1", prestamo.fechaLimite.plusDays(2))
		);

		assertNotNull(devolucion.multaGenerada());
		assertEquals(2L, devolucion.multaGenerada().unidadesRetraso);
		assertEquals(8000.0, devolucion.multaGenerada().monto);
		assertEquals("PENDIENTE", devolucion.multaGenerada().estado);
		assertTrue(devolucion.personaSancionada());
	}

	@Test
	@DisplayName("E12: Persona paga su única multa -> multa pagada y persona habilitada")
	void e12_personaPagaUnicaMultaQuedaHabilitada() {
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME)
		);
		DevolucionResponse devolucion = service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-DVD-1", prestamo.fechaLimite.plusDays(2))
		);

		PagarMultaResponse pago = service.pagarMulta(
				devolucion.multaGenerada().id,
				new PagarMultaRequest(BIBLIOTECARIO)
		);

		assertEquals("PAGADA", pago.multa().estado);
		assertFalse(pago.personaSancionada());
		assertEquals(0L, pago.multasPendientesRestantes());
	}

	@Test
	@DisplayName("E13: Persona con 2 multas paga solo una -> sigue sancionada")
	void e13_personaConDosMultasPagaUnaSigueSancionada() {
		// Toma 2 préstamos antes de estar sancionada
		Prestamo p1 = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-DVD-1", BASE_TIME)
		);
		Prestamo p2 = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EXT-1", "INS-REV-1", BASE_TIME)
		);

		// Devuelve ambos tarde generando 2 multas pendientes
		DevolucionResponse d1 = service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-DVD-1", p1.fechaLimite.plusDays(1))
		);
		service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-REV-1", p2.fechaLimite.plusDays(1))
		);

		// Paga únicamente la primera multa
		PagarMultaResponse pago = service.pagarMulta(
				d1.multaGenerada().id,
				new PagarMultaRequest(BIBLIOTECARIO)
		);

		assertEquals("PAGADA", pago.multa().estado);
		assertTrue(pago.personaSancionada());
		assertEquals(1L, pago.multasPendientesRestantes());
	}

	@Test
	@DisplayName("Regla de sede: Computadora solo se presta dentro de la sede de la persona, otros insumos sí entre sedes")
	void reglaSedeComputadoraVsOtrosInsumos() {
		// PER-EST-1 está en SEDE-CENTRAL y puede tomar INS-LIB-3 que está en SEDE-NORTE
		Prestamo prestamoLibroOtraSede = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-LIB-3", BASE_TIME)
		);
		assertEquals("ACTIVO", prestamoLibroOtraSede.estado);

		// PER-EST-1 (SEDE-CENTRAL) NO puede tomar INS-COM-1 (SEDE-NORTE)
		ReglaNegocioException ex = assertThrows(
				ReglaNegocioException.class,
				() -> service.registrarPrestamo(new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-COM-1", BASE_TIME))
		);
		assertEquals("SEDE_COMPUTADORA", ex.getRule());
	}

	@Test
	@DisplayName("Fracción de retraso: 1 hora y 1 minuto en computadora cuenta como 2 horas ($6.000 Estudiante)")
	void fraccionRetrasoCuentaComoUnidadCompleta() {
		// PER-EST-1 (SEDE-CENTRAL) toma INS-COM-2 (SEDE-CENTRAL) -> límite 2 horas
		Prestamo prestamo = service.registrarPrestamo(
				new RegistrarPrestamoRequest(BIBLIOTECARIO, "PER-EST-1", "INS-COM-2", BASE_TIME)
		);
		assertEquals(BASE_TIME.plusHours(2), prestamo.fechaLimite);

		DevolucionResponse devolucion = service.registrarDevolucion(
				new RegistrarDevolucionRequest(BIBLIOTECARIO, "INS-COM-2", prestamo.fechaLimite.plusHours(1).plusMinutes(1))
		);

		assertNotNull(devolucion.multaGenerada());
		assertEquals(2L, devolucion.multaGenerada().unidadesRetraso);
		assertEquals("HORAS", devolucion.multaGenerada().unidadTiempo);
		assertEquals(6000.0, devolucion.multaGenerada().monto);
	}
}
