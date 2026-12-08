package com.sofka.bookstore.dto;

import com.sofka.bookstore.model.Multa;

public record PagarMultaResponse(
		Multa multa,
		boolean personaSancionada,
		long multasPendientesRestantes
) {
}
