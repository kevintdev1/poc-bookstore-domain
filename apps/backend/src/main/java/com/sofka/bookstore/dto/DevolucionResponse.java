package com.sofka.bookstore.dto;

import com.sofka.bookstore.model.Insumo;
import com.sofka.bookstore.model.Multa;
import com.sofka.bookstore.model.Prestamo;

public record DevolucionResponse(
		Prestamo prestamo,
		Insumo insumo,
		Multa multaGenerada,
		boolean personaSancionada
) {
}
