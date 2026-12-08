package com.sofka.bookstore.service;

import com.sofka.bookstore.dto.AporteResponse;
import com.sofka.bookstore.dto.DevolucionResponse;
import com.sofka.bookstore.dto.PagarMultaRequest;
import com.sofka.bookstore.dto.PagarMultaResponse;
import com.sofka.bookstore.dto.PrestamoResponse;
import com.sofka.bookstore.dto.RegistrarAporteRequest;
import com.sofka.bookstore.dto.RegistrarDevolucionRequest;
import com.sofka.bookstore.dto.RegistrarPrestamoRequest;
import com.sofka.bookstore.model.Insumo;
import com.sofka.bookstore.model.Multa;
import com.sofka.bookstore.model.Operacion;
import com.sofka.bookstore.model.Persona;
import com.sofka.bookstore.model.Prestamo;
import com.sofka.bookstore.model.Sede;
import com.sofka.bookstore.repository.BibliotecaDataStore;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// [VIOLACION-POO: ABSTRACCION] God Class: concentra préstamos, devoluciones, multas, aportes,
// validaciones de todas las reglas R1-R6, cálculos de plazos/tarifas y acceso directo a las colecciones internas.
// [VIOLACION-POO: POLIMORFISMO] Toda variación por tipo de Persona o Insumo se resuelve con cadenas
// repetidas de if/else sobre Strings mágicos en múltiples métodos de esta clase.
@Service
public class BibliotecaService {

	private static final long MS_POR_HORA = 3_600_000L;
	private static final long MS_POR_DIA = 86_400_000L;

	private final BibliotecaDataStore store;

	public BibliotecaService(BibliotecaDataStore store) {
		this.store = store;
	}

	// --- Consultas ---

	public List<Sede> listarSedes() {
		return new ArrayList<>(store.sedes.values());
	}

	public List<Persona> listarPersonas(String sedeId, String tipo) {
		List<Persona> resultado = new ArrayList<>();
		for (Persona persona : store.personas.values()) {
			if (sedeId != null && !sedeId.isBlank() && !sedeId.equals(persona.sedeId)) {
				continue;
			}
			if (tipo != null && !tipo.isBlank() && !tipo.equalsIgnoreCase(persona.tipo)) {
				continue;
			}
			resultado.add(persona);
		}
		return resultado;
	}

	public List<Insumo> listarInsumos(String sedeId, String tipo, String estado) {
		List<Insumo> resultado = new ArrayList<>();
		for (Insumo insumo : store.insumos.values()) {
			if (sedeId != null && !sedeId.isBlank() && !sedeId.equals(insumo.sedeId)) {
				continue;
			}
			if (tipo != null && !tipo.isBlank() && !tipo.equalsIgnoreCase(insumo.tipo)) {
				continue;
			}
			if (estado != null && !estado.isBlank() && !estado.equalsIgnoreCase(insumo.estado)) {
				continue;
			}
			resultado.add(insumo);
		}
		return resultado;
	}

	public List<PrestamoResponse> listarPrestamos(String estado, String personaId) {
		LocalDateTime ahora = LocalDateTime.now();
		List<PrestamoResponse> resultado = new ArrayList<>();
		for (Prestamo prestamo : store.prestamos) {
			if (estado != null && !estado.isBlank() && !estado.equalsIgnoreCase(prestamo.estado)) {
				continue;
			}
			if (personaId != null && !personaId.isBlank() && !personaId.equals(prestamo.personaId)) {
				continue;
			}
			resultado.add(PrestamoResponse.from(prestamo, ahora));
		}
		resultado.sort(Comparator.comparing(PrestamoResponse::fechaPrestamo).reversed());
		return resultado;
	}

	public List<Multa> listarMultas(String estado, String personaId) {
		List<Multa> resultado = new ArrayList<>();
		for (Multa multa : store.multas) {
			if (estado != null && !estado.isBlank() && !estado.equalsIgnoreCase(multa.estado)) {
				continue;
			}
			if (personaId != null && !personaId.isBlank() && !personaId.equals(multa.personaId)) {
				continue;
			}
			resultado.add(multa);
		}
		resultado.sort(Comparator.comparing((Multa m) -> m.fechaGeneracion).reversed());
		return resultado;
	}

	public List<Operacion> listarOperaciones() {
		List<Operacion> copia = new ArrayList<>(store.operaciones);
		copia.sort(Comparator.comparing((Operacion o) -> o.fecha).reversed());
		return copia;
	}

	public void reiniciarDatosSemilla() {
		store.reset();
	}

	// --- Operaciones de Negocio ---

	public synchronized Prestamo registrarPrestamo(RegistrarPrestamoRequest request) {
		if (request == null || isBlank(request.bibliotecarioId()) || isBlank(request.personaId())
				|| isBlank(request.insumoCodigo())) {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Debe indicar bibliotecario, persona e insumo para registrar el préstamo."
			);
		}

		Persona bibliotecario = obtenerBibliotecarioValido(request.bibliotecarioId());
		Persona persona = obtenerPersona(request.personaId());
		Insumo insumo = obtenerInsumo(request.insumoCodigo());

		// [VIOLACION-POO: POLIMORFISMO] Regla R5 verificada mediante comparación explícita de String 'tipo'
		// porque BIBLIOTECARIO comparte la misma clase Persona que los prestatarios.
		if ("BIBLIOTECARIO".equals(persona.tipo)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R5",
					"El bibliotecario no puede tomar insumos prestados."
			);
		}

		// Regla R1: Una persona sancionada no puede tomar préstamos
		if (persona.sancionada) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R1",
					"La persona está sancionada y no puede tomar préstamos."
			);
		}

		// Regla R2: Máximo 3 insumos prestados simultáneamente
		if (persona.prestamosActivos.size() >= 3) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R2",
					"La persona ya tiene el máximo permitido de 3 insumos prestados."
			);
		}

		// Regla R6: Solo se puede prestar un insumo disponible
		if (!"DISPONIBLE".equals(insumo.estado)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R6",
					"El insumo " + insumo.codigo + " no está disponible para préstamo."
			);
		}

		// [VIOLACION-POO: POLIMORFISMO] Regla especial de sede para COMPUTADORA resuelta con if sobre String.
		if ("COMPUTADORA".equals(insumo.tipo) && !persona.sedeId.equals(insumo.sedeId)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"SEDE_COMPUTADORA",
					"Las computadoras solo se pueden prestar dentro de la sede donde está registrada la persona."
			);
		}

		LocalDateTime fechaPrestamo = request.fechaPrestamo() != null
				? request.fechaPrestamo()
				: LocalDateTime.now();
		LocalDateTime fechaLimite = calcularFechaLimite(persona, insumo, fechaPrestamo);

		String prestamoId = "PRE-" + (store.secuenciaPrestamo++);
		Prestamo prestamo = new Prestamo(
				prestamoId,
				persona.id,
				insumo.codigo,
				bibliotecario.id,
				fechaPrestamo,
				fechaLimite,
				null,
				"ACTIVO"
		);

		// [VIOLACION-POO: ENCAPSULAMIENTO] Mutación directa de atributos públicos y listas internas sin invariantes.
		insumo.estado = "PRESTADO";
		persona.prestamosActivos.add(insumo.codigo);
		store.prestamos.add(prestamo);

		registrarOperacion(
				"PRESTAMO",
				fechaPrestamo,
				bibliotecario.id,
				persona.id,
				insumo.codigo,
				insumo.sedeId,
				"Préstamo " + prestamoId + " registrado. Fecha límite: " + fechaLimite
		);

		return prestamo;
	}

	public synchronized DevolucionResponse registrarDevolucion(RegistrarDevolucionRequest request) {
		if (request == null || isBlank(request.bibliotecarioId()) || isBlank(request.insumoCodigo())) {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Debe indicar bibliotecario y código del insumo para registrar la devolución."
			);
		}

		Persona bibliotecario = obtenerBibliotecarioValido(request.bibliotecarioId());
		Insumo insumo = obtenerInsumo(request.insumoCodigo());

		// Regla R3: No se puede devolver un insumo que no tiene un préstamo activo
		Prestamo prestamoActivo = null;
		for (Prestamo p : store.prestamos) {
			if (insumo.codigo.equals(p.insumoCodigo) && "ACTIVO".equals(p.estado)) {
				prestamoActivo = p;
				break;
			}
		}

		if (prestamoActivo == null || !"PRESTADO".equals(insumo.estado)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R3",
					"No se puede devolver el insumo " + insumo.codigo + " porque no tiene un préstamo activo."
			);
		}

		Persona persona = obtenerPersona(prestamoActivo.personaId);
		LocalDateTime fechaDevolucion = request.fechaDevolucion() != null
				? request.fechaDevolucion()
				: LocalDateTime.now();

		if (fechaDevolucion.isBefore(prestamoActivo.fechaPrestamo)) {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"La fecha de devolución no puede ser anterior a la fecha del préstamo."
			);
		}

		// [VIOLACION-POO: ENCAPSULAMIENTO] Cambio de estado directo sobre campos públicos de 3 entidades distintas.
		prestamoActivo.fechaDevolucion = fechaDevolucion;
		prestamoActivo.estado = "DEVUELTO";
		insumo.estado = "DISPONIBLE";
		persona.prestamosActivos.remove(insumo.codigo);

		registrarOperacion(
				"DEVOLUCION",
				fechaDevolucion,
				bibliotecario.id,
				persona.id,
				insumo.codigo,
				insumo.sedeId,
				"Devolución del préstamo " + prestamoActivo.id
		);

		long unidadesRetraso = calcularUnidadesRetraso(insumo, prestamoActivo.fechaLimite, fechaDevolucion);
		Multa multaGenerada = null;

		if (unidadesRetraso > 0) {
			double monto = calcularMontoMulta(persona, insumo, unidadesRetraso);
			String unidadTiempo = "COMPUTADORA".equals(insumo.tipo) ? "HORAS" : "DIAS";
			String multaId = "MUL-" + (store.secuenciaMulta++);

			multaGenerada = new Multa(
					multaId,
					persona.id,
					prestamoActivo.id,
					insumo.codigo,
					unidadesRetraso,
					unidadTiempo,
					monto,
					"PENDIENTE",
					fechaDevolucion,
					null
			);
			store.multas.add(multaGenerada);

			// [VIOLACION-POO: ENCAPSULAMIENTO] Modificación directa de la bandera de sanción.
			persona.sancionada = true;

			registrarOperacion(
					"MULTA",
					fechaDevolucion,
					bibliotecario.id,
					persona.id,
					insumo.codigo,
					insumo.sedeId,
					"Multa " + multaId + " generada por " + unidadesRetraso + " " + unidadTiempo
							+ " de retraso. Monto: $" + (long) monto
			);
		}

		return new DevolucionResponse(prestamoActivo, insumo, multaGenerada, persona.sancionada);
	}

	public synchronized PagarMultaResponse pagarMulta(String multaId, PagarMultaRequest request) {
		if (request == null || isBlank(request.bibliotecarioId())) {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Debe indicar el bibliotecario que registra el pago de la multa."
			);
		}

		Persona bibliotecario = obtenerBibliotecarioValido(request.bibliotecarioId());

		Multa multa = null;
		for (Multa m : store.multas) {
			if (multaId.equals(m.id)) {
				multa = m;
				break;
			}
		}

		if (multa == null) {
			throw new ReglaNegocioException(
					HttpStatus.NOT_FOUND,
					"NO_ENCONTRADO",
					"No se encontró la multa con id " + multaId + "."
			);
		}

		if ("PAGADA".equals(multa.estado)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"MULTA_YA_PAGADA",
					"La multa " + multaId + " ya se encuentra pagada."
			);
		}

		// [VIOLACION-POO: ENCAPSULAMIENTO] Estado de multa y sanción de persona mutados manualmente.
		LocalDateTime ahora = LocalDateTime.now();
		multa.estado = "PAGADA";
		multa.fechaPago = ahora;

		Persona persona = obtenerPersona(multa.personaId);
		long pendientes = 0;
		for (Multa m : store.multas) {
			if (persona.id.equals(m.personaId) && "PENDIENTE".equals(m.estado)) {
				pendientes++;
			}
		}

		persona.sancionada = pendientes > 0;

		registrarOperacion(
				"MULTA",
				ahora,
				bibliotecario.id,
				persona.id,
				multa.insumoCodigo,
				persona.sedeId,
				"Pago registrado de multa " + multa.id + " ($" + (long) multa.monto + "). Pendientes restantes: " + pendientes
		);

		return new PagarMultaResponse(multa, persona.sancionada, pendientes);
	}

	public synchronized AporteResponse registrarAporte(RegistrarAporteRequest request) {
		if (request == null || isBlank(request.bibliotecarioId()) || isBlank(request.personaId())
				|| isBlank(request.sedeId()) || isBlank(request.codigo())
				|| isBlank(request.titulo()) || isBlank(request.tipo())) {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Debe completar bibliotecario, aportante, sede, código, título y tipo de insumo."
			);
		}

		Persona bibliotecario = obtenerBibliotecarioValido(request.bibliotecarioId());
		Persona aportante = obtenerPersona(request.personaId());
		Sede sede = store.sedes.get(request.sedeId());
		if (sede == null) {
			throw new ReglaNegocioException(
					HttpStatus.NOT_FOUND,
					"NO_ENCONTRADO",
					"No existe la sede " + request.sedeId() + "."
			);
		}

		// [VIOLACION-POO: POLIMORFISMO] Regla R4 resuelta consultando Strings de tipo de persona.
		if (!"PROFESOR".equals(aportante.tipo) && !"INVESTIGADOR".equals(aportante.tipo)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R4",
					"Solo Profesor e Investigador pueden hacer aportes de nuevo material."
			);
		}

		String codigoNormalizado = request.codigo().trim().toUpperCase();
		if (store.insumos.containsKey(codigoNormalizado)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"CODIGO_DUPLICADO",
					"Ya existe un insumo registrado con el código " + codigoNormalizado + "."
			);
		}

		String tipoNormalizado = request.tipo().trim().toUpperCase();
		String autor = null;
		String edicion = null;
		Integer duracionMinutos = null;
		String especificaciones = null;

		// [VIOLACION-POO: POLIMORFISMO & HERENCIA] Otro bloque if/else para decidir qué campo del
		// "Saco de Atributos" de Insumo llenar y cuáles dejar en null según el tipo String.
		if ("LIBRO".equals(tipoNormalizado)) {
			if (isBlank(request.autor())) {
				throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "VALIDACION", "Un libro requiere autor.");
			}
			autor = request.autor().trim();
		} else if ("REVISTA".equals(tipoNormalizado)) {
			if (isBlank(request.edicion())) {
				throw new ReglaNegocioException(HttpStatus.BAD_REQUEST, "VALIDACION", "Una revista requiere edición.");
			}
			edicion = request.edicion().trim();
		} else if ("DVD".equals(tipoNormalizado)) {
			if (request.duracionMinutos() == null || request.duracionMinutos() <= 0) {
				throw new ReglaNegocioException(
						HttpStatus.BAD_REQUEST,
						"VALIDACION",
						"Un DVD requiere duración en minutos mayor a 0."
				);
			}
			duracionMinutos = request.duracionMinutos();
		} else if ("COMPUTADORA".equals(tipoNormalizado)) {
			if (isBlank(request.especificaciones())) {
				throw new ReglaNegocioException(
						HttpStatus.BAD_REQUEST,
						"VALIDACION",
						"Una computadora requiere especificaciones técnicas."
				);
			}
			especificaciones = request.especificaciones().trim();
		} else {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Tipo de insumo no soportado: " + tipoNormalizado
			);
		}

		Insumo nuevoInsumo = new Insumo(
				codigoNormalizado,
				request.titulo().trim(),
				sede.id,
				"DISPONIBLE",
				tipoNormalizado,
				autor,
				edicion,
				duracionMinutos,
				especificaciones
		);

		store.insumos.put(nuevoInsumo.codigo, nuevoInsumo);

		Operacion operacion = registrarOperacion(
				"APORTE",
				LocalDateTime.now(),
				bibliotecario.id,
				aportante.id,
				nuevoInsumo.codigo,
				sede.id,
				"Aporte de " + nuevoInsumo.tipo + " '" + nuevoInsumo.titulo + "' en " + sede.nombre
		);

		return new AporteResponse(nuevoInsumo, operacion);
	}

	// --- Cálculos de Dominio (con violación explícita de Polimorfismo) ---

	// [VIOLACION-POO: POLIMORFISMO] Cadenas if/else combinando insumo.tipo y persona.tipo
	// con la excepción acoplada de COMPUTADORA + INVESTIGADOR.
	public LocalDateTime calcularFechaLimite(Persona persona, Insumo insumo, LocalDateTime fechaPrestamo) {
		if ("COMPUTADORA".equals(insumo.tipo)) {
			// Excepción en la computadora: el factor de plazo no aplica (2h todos, 4h Investigador)
			if ("INVESTIGADOR".equals(persona.tipo)) {
				return fechaPrestamo.plusHours(4);
			}
			return fechaPrestamo.plusHours(2);
		}

		int plazoBaseDias;
		if ("LIBRO".equals(insumo.tipo)) {
			plazoBaseDias = 14;
		} else if ("REVISTA".equals(insumo.tipo)) {
			plazoBaseDias = 8;
		} else if ("DVD".equals(insumo.tipo)) {
			plazoBaseDias = 4;
		} else {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Tipo de insumo desconocido para cálculo de plazo: " + insumo.tipo
			);
		}

		double factorPlazo;
		if ("ESTUDIANTE".equals(persona.tipo)) {
			factorPlazo = 1.0;
		} else if ("PROFESOR".equals(persona.tipo)) {
			factorPlazo = 2.0;
		} else if ("INVESTIGADOR".equals(persona.tipo)) {
			factorPlazo = 2.0;
		} else if ("EXTERNO".equals(persona.tipo)) {
			factorPlazo = 0.5;
		} else {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"R5",
					"Tipo de persona no habilitado para préstamos: " + persona.tipo
			);
		}

		long diasTotales = Math.round(plazoBaseDias * factorPlazo);
		return fechaPrestamo.plusDays(diasTotales);
	}

	// [VIOLACION-POO: POLIMORFISMO] Condicional repetido sobre insumo.tipo para distinguir horas vs días.
	public long calcularUnidadesRetraso(Insumo insumo, LocalDateTime fechaLimite, LocalDateTime fechaDevolucion) {
		if (!fechaDevolucion.isAfter(fechaLimite)) {
			return 0L;
		}
		long millisRetraso = Duration.between(fechaLimite, fechaDevolucion).toMillis();
		if ("COMPUTADORA".equals(insumo.tipo)) {
			return (millisRetraso + MS_POR_HORA - 1) / MS_POR_HORA;
		}
		return (millisRetraso + MS_POR_DIA - 1) / MS_POR_DIA;
	}

	// [VIOLACION-POO: POLIMORFISMO] Tercer bloque duplicado de if/else sobre insumo.tipo y persona.tipo
	// para obtener tarifa y factor de multa. Agregar un nuevo tipo obliga a modificar todos estos métodos.
	public double calcularMontoMulta(Persona persona, Insumo insumo, long unidadesRetraso) {
		if (unidadesRetraso <= 0) {
			return 0.0;
		}

		double tarifaInsumo;
		if ("LIBRO".equals(insumo.tipo)) {
			tarifaInsumo = 1000.0;
		} else if ("REVISTA".equals(insumo.tipo)) {
			tarifaInsumo = 500.0;
		} else if ("DVD".equals(insumo.tipo)) {
			tarifaInsumo = 2000.0;
		} else if ("COMPUTADORA".equals(insumo.tipo)) {
			tarifaInsumo = 3000.0;
		} else {
			throw new ReglaNegocioException(
					HttpStatus.BAD_REQUEST,
					"VALIDACION",
					"Tipo de insumo desconocido para tarifa de multa: " + insumo.tipo
			);
		}

		double factorMulta;
		if ("ESTUDIANTE".equals(persona.tipo)) {
			factorMulta = 1.0;
		} else if ("PROFESOR".equals(persona.tipo)) {
			factorMulta = 0.5;
		} else if ("INVESTIGADOR".equals(persona.tipo)) {
			factorMulta = 1.0;
		} else if ("EXTERNO".equals(persona.tipo)) {
			factorMulta = 2.0;
		} else {
			factorMulta = 1.0;
		}

		return unidadesRetraso * tarifaInsumo * factorMulta;
	}

	// --- Auxiliares ---

	private Persona obtenerBibliotecarioValido(String bibliotecarioId) {
		Persona bibliotecario = obtenerPersona(bibliotecarioId);
		// [VIOLACION-POO: POLIMORFISMO] Verificación por String en vez de un tipo/rol diferenciado.
		if (!"BIBLIOTECARIO".equals(bibliotecario.tipo)) {
			throw new ReglaNegocioException(
					HttpStatus.CONFLICT,
					"OPERACION",
					"Todas las operaciones deben ser registradas por un bibliotecario."
			);
		}
		return bibliotecario;
	}

	private Persona obtenerPersona(String personaId) {
		Persona persona = store.personas.get(personaId);
		if (persona == null) {
			throw new ReglaNegocioException(
					HttpStatus.NOT_FOUND,
					"NO_ENCONTRADO",
					"No se encontró la persona con id " + personaId + "."
			);
		}
		return persona;
	}

	private Insumo obtenerInsumo(String insumoCodigo) {
		Insumo insumo = store.insumos.get(insumoCodigo);
		if (insumo == null) {
			throw new ReglaNegocioException(
					HttpStatus.NOT_FOUND,
					"NO_ENCONTRADO",
					"No se encontró el insumo con código " + insumoCodigo + "."
			);
		}
		return insumo;
	}

	private Operacion registrarOperacion(
			String tipo,
			LocalDateTime fecha,
			String bibliotecarioId,
			String personaId,
			String insumoCodigo,
			String sedeId,
			String detalle
	) {
		String operacionId = "OP-" + (store.secuenciaOperacion++);
		Operacion operacion = new Operacion(
				operacionId,
				tipo,
				fecha,
				bibliotecarioId,
				personaId,
				insumoCodigo,
				sedeId,
				detalle
		);
		store.operaciones.add(operacion);
		return operacion;
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}
