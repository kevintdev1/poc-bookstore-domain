package com.sofka.bookstore.dto;

import com.sofka.bookstore.model.Insumo;
import com.sofka.bookstore.model.Operacion;

public record AporteResponse(
		Insumo insumo,
		Operacion operacion
) {
}
