package com.sofka.bookstore.controller;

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
import com.sofka.bookstore.service.BibliotecaService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BibliotecaController {

	private final BibliotecaService bibliotecaService;

	public BibliotecaController(BibliotecaService bibliotecaService) {
		this.bibliotecaService = bibliotecaService;
	}

	@GetMapping("/sedes")
	public List<Sede> listarSedes() {
		return bibliotecaService.listarSedes();
	}

	@GetMapping("/personas")
	public List<Persona> listarPersonas(
			@RequestParam(required = false) String sedeId,
			@RequestParam(required = false) String tipo
	) {
		return bibliotecaService.listarPersonas(sedeId, tipo);
	}

	@GetMapping("/insumos")
	public List<Insumo> listarInsumos(
			@RequestParam(required = false) String sedeId,
			@RequestParam(required = false) String tipo,
			@RequestParam(required = false) String estado
	) {
		return bibliotecaService.listarInsumos(sedeId, tipo, estado);
	}

	@GetMapping("/prestamos")
	public List<PrestamoResponse> listarPrestamos(
			@RequestParam(required = false) String estado,
			@RequestParam(required = false) String personaId
	) {
		return bibliotecaService.listarPrestamos(estado, personaId);
	}

	@PostMapping("/prestamos")
	public ResponseEntity<Prestamo> registrarPrestamo(@RequestBody RegistrarPrestamoRequest request) {
		Prestamo prestamo = bibliotecaService.registrarPrestamo(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(prestamo);
	}

	@PostMapping("/prestamos/devolucion")
	public DevolucionResponse registrarDevolucion(@RequestBody RegistrarDevolucionRequest request) {
		return bibliotecaService.registrarDevolucion(request);
	}

	@GetMapping("/multas")
	public List<Multa> listarMultas(
			@RequestParam(required = false) String estado,
			@RequestParam(required = false) String personaId
	) {
		return bibliotecaService.listarMultas(estado, personaId);
	}

	@PostMapping("/multas/{multaId}/pagar")
	public PagarMultaResponse pagarMulta(
			@PathVariable String multaId,
			@RequestBody PagarMultaRequest request
	) {
		return bibliotecaService.pagarMulta(multaId, request);
	}

	@PostMapping("/aportes")
	public ResponseEntity<AporteResponse> registrarAporte(@RequestBody RegistrarAporteRequest request) {
		AporteResponse aporte = bibliotecaService.registrarAporte(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(aporte);
	}

	@GetMapping("/operaciones")
	public List<Operacion> listarOperaciones() {
		return bibliotecaService.listarOperaciones();
	}

	@PostMapping("/reset")
	public Map<String, String> reiniciarDatos() {
		bibliotecaService.reiniciarDatosSemilla();
		return Map.of("message", "Datos semilla reiniciados correctamente.");
	}
}
