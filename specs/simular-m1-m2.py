#!/usr/bin/env python3
"""
Simulación reproducible de los escenarios de mantenimiento M1 (AUDIOLIBRO) y M2 (EGRESADO)
sobre una COPIA TEMPORAL del código fuente de producción (apps/backend/src/main/java).

No modifica el código de producción ni ejecuta comandos de git.
Uso:
    python3 specs/simular-m1-m2.py
"""

from __future__ import annotations

import difflib
import re
import shutil
import tempfile
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
SRC_MAIN = REPO_ROOT / "apps" / "backend" / "src" / "main" / "java" / "com" / "sofka" / "bookstore"


def replace_once(path: Path, target: str, replacement: str) -> None:
    content = path.read_text(encoding="utf-8")
    count = content.count(target)
    if count != 1:
        raise RuntimeError(f"Se esperaba 1 coincidencia en {path.name}, pero hubo {count} para:\n{target}")
    path.write_text(content.replace(target, replacement, 1), encoding="utf-8")


def apply_m1_audiolibro(root: Path) -> list[dict[str, str]]:
    """Aplica el alta de AUDIOLIBRO (campo narrador, plazo base 7d, tarifa $1.500/día)."""
    bloques_if_else: list[dict[str, str]] = []

    # 1. model/Insumo.java
    insumo_file = root / "model" / "Insumo.java"
    replace_once(
        insumo_file,
        '\tpublic String tipo;   // "LIBRO" | "REVISTA" | "DVD" | "COMPUTADORA"',
        '\tpublic String tipo;   // "LIBRO" | "REVISTA" | "DVD" | "COMPUTADORA" | "AUDIOLIBRO"',
    )
    replace_once(
        insumo_file,
        "\tpublic String especificaciones;\n",
        "\tpublic String especificaciones;\n\tpublic String narrador;\n",
    )
    replace_once(
        insumo_file,
        "\t\t\tInteger duracionMinutos,\n\t\t\tString especificaciones\n\t) {\n",
        "\t\t\tInteger duracionMinutos,\n\t\t\tString especificaciones,\n\t\t\tString narrador\n\t) {\n",
    )
    replace_once(
        insumo_file,
        "\t\tthis.especificaciones = especificaciones;\n\t}",
        "\t\tthis.especificaciones = especificaciones;\n\t\tthis.narrador = narrador;\n\t}",
    )

    # 2. dto/RegistrarAporteRequest.java
    dto_file = root / "dto" / "RegistrarAporteRequest.java"
    replace_once(
        dto_file,
        "\t\tInteger duracionMinutos,\n\t\tString especificaciones\n)",
        "\t\tInteger duracionMinutos,\n\t\tString especificaciones,\n\t\tString narrador\n)",
    )

    # 3. repository/BibliotecaDataStore.java (actualizar constructores existentes + agregar semilla)
    store_file = root / "repository" / "BibliotecaDataStore.java"
    store_text = store_file.read_text(encoding="utf-8")
    # Cada instancia semilla actual de Insumo debe agregar ", null" para narrador
    replacements = [
        ('"Gang of Four", null, null, null', '"Gang of Four", null, null, null, null'),
        ('"Martin Fowler", null, null, null', '"Martin Fowler", null, null, null, null'),
        ('"Joshua Bloch", null, null, null', '"Joshua Bloch", null, null, null, null'),
        ('null, "Vol. 43 No. 2", null, null', 'null, "Vol. 43 No. 2", null, null, null'),
        ('null, null, 90, null', 'null, null, 90, null, null'),
        ('null, null, null, "32GB RAM / 1TB SSD / Linux"', 'null, null, null, "32GB RAM / 1TB SSD / Linux", null'),
        ('null, null, null, "16GB RAM / 512GB SSD / Ubuntu"', 'null, null, null, "16GB RAM / 512GB SSD / Ubuntu", null'),
    ]
    for old, new in replacements:
        assert store_text.count(old) == 1, f"No se encontró semilla esperada: {old}"
        store_text = store_text.replace(old, new, 1)
    store_text = store_text.replace(
        '\t\t));\n\t}\n}',
        '\t\t));\n'
        '\t\tinsumos.put("INS-AUD-1", new Insumo(\n'
        '\t\t\t\t"INS-AUD-1", "Clean Architecture Audio", "SEDE-CENTRAL", "DISPONIBLE", "AUDIOLIBRO",\n'
        '\t\t\t\tnull, null, null, null, "Carlos Narrador"\n'
        '\t\t));\n'
        '\t}\n}',
        1,
    )
    store_file.write_text(store_text, encoding="utf-8")

    # 4. service/BibliotecaService.java
    service_file = root / "service" / "BibliotecaService.java"

    # Bloque if/else #1: registrarAporte
    replace_once(
        service_file,
        "\t\tString especificaciones = null;\n",
        "\t\tString especificaciones = null;\n\t\tString narrador = null;\n",
    )
    replace_once(
        service_file,
        '\t\t\tespecificaciones = request.especificaciones().trim();\n\t\t} else {',
        '\t\t\tespecificaciones = request.especificaciones().trim();\n'
        '\t\t} else if ("AUDIOLIBRO".equals(tipoNormalizado)) {\n'
        '\t\t\tif (isBlank(request.narrador())) {\n'
        '\t\t\t\tthrow new ReglaNegocioException(\n'
        '\t\t\t\t\t\tHttpStatus.BAD_REQUEST,\n'
        '\t\t\t\t\t\t"VALIDACION",\n'
        '\t\t\t\t\t\t"Un audiolibro requiere narrador."\n'
        '\t\t\t\t);\n'
        '\t\t\t}\n'
        '\t\t\tnarrador = request.narrador().trim();\n'
        '\t\t} else {',
    )
    replace_once(
        service_file,
        "\t\t\t\tduracionMinutos,\n\t\t\t\tespecificaciones\n\t\t);",
        "\t\t\t\tduracionMinutos,\n\t\t\t\tespecificaciones,\n\t\t\t\tnarrador\n\t\t);",
    )
    bloques_if_else.append({
        "metodo": "BibliotecaService.registrarAporte",
        "cambio": 'Nueva rama else if ("AUDIOLIBRO".equals(tipoNormalizado)) para validar/copiar narrador',
    })

    # Bloque if/else #2: calcularFechaLimite
    replace_once(
        service_file,
        '\t\t} else if ("DVD".equals(insumo.tipo)) {\n\t\t\tplazoBaseDias = 4;\n\t\t} else {',
        '\t\t} else if ("DVD".equals(insumo.tipo)) {\n\t\t\tplazoBaseDias = 4;\n'
        '\t\t} else if ("AUDIOLIBRO".equals(insumo.tipo)) {\n\t\t\tplazoBaseDias = 7;\n\t\t} else {',
    )
    bloques_if_else.append({
        "metodo": "BibliotecaService.calcularFechaLimite",
        "cambio": 'Nueva rama else if ("AUDIOLIBRO".equals(insumo.tipo)) con plazoBaseDias = 7',
    })

    # Bloque if/else #3: calcularMontoMulta
    replace_once(
        service_file,
        '\t\t} else if ("COMPUTADORA".equals(insumo.tipo)) {\n\t\t\ttarifaInsumo = 3000.0;\n\t\t} else {',
        '\t\t} else if ("COMPUTADORA".equals(insumo.tipo)) {\n\t\t\ttarifaInsumo = 3000.0;\n'
        '\t\t} else if ("AUDIOLIBRO".equals(insumo.tipo)) {\n\t\t\ttarifaInsumo = 1500.0;\n\t\t} else {',
    )
    bloques_if_else.append({
        "metodo": "BibliotecaService.calcularMontoMulta",
        "cambio": 'Nueva rama else if ("AUDIOLIBRO".equals(insumo.tipo)) con tarifaInsumo = 1500.0',
    })

    return bloques_if_else


def apply_m2_egresado(root: Path) -> list[dict[str, str]]:
    """Aplica el alta de EGRESADO (factorPlazo 0.75, factorMulta 1.5, autorizado a aportar en R4)."""
    bloques_if_else: list[dict[str, str]] = []

    # 1. model/Persona.java
    persona_file = root / "model" / "Persona.java"
    replace_once(
        persona_file,
        '\tpublic String tipo; // "ESTUDIANTE" | "PROFESOR" | "INVESTIGADOR" | "EXTERNO" | "BIBLIOTECARIO"',
        '\tpublic String tipo; // "ESTUDIANTE" | "PROFESOR" | "INVESTIGADOR" | "EXTERNO" | "BIBLIOTECARIO" | "EGRESADO"',
    )

    # 2. repository/BibliotecaDataStore.java
    store_file = root / "repository" / "BibliotecaDataStore.java"
    replace_once(
        store_file,
        '\t\tpersonas.put("PER-EST-2", new Persona("PER-EST-2", "Sofía Castro", "SEDE-NORTE", "ESTUDIANTE"));\n',
        '\t\tpersonas.put("PER-EST-2", new Persona("PER-EST-2", "Sofía Castro", "SEDE-NORTE", "ESTUDIANTE"));\n'
        '\t\tpersonas.put("PER-EGR-1", new Persona("PER-EGR-1", "Luis Vargas", "SEDE-CENTRAL", "EGRESADO"));\n',
    )

    # 3. service/BibliotecaService.java
    service_file = root / "service" / "BibliotecaService.java"

    # Bloque if/else #1: registrarAporte (regla R4)
    replace_once(
        service_file,
        '\t\tif (!"PROFESOR".equals(aportante.tipo) && !"INVESTIGADOR".equals(aportante.tipo)) {',
        '\t\tif (!"PROFESOR".equals(aportante.tipo) && !"INVESTIGADOR".equals(aportante.tipo) && !"EGRESADO".equals(aportante.tipo)) {',
    )
    bloques_if_else.append({
        "metodo": "BibliotecaService.registrarAporte",
        "cambio": 'Condicional de regla R4 ampliado con !"EGRESADO".equals(aportante.tipo)',
    })

    # Bloque if/else #2: calcularFechaLimite (factor de plazo)
    replace_once(
        service_file,
        '\t\t} else if ("EXTERNO".equals(persona.tipo)) {\n\t\t\tfactorPlazo = 0.5;\n\t\t} else {',
        '\t\t} else if ("EXTERNO".equals(persona.tipo)) {\n\t\t\tfactorPlazo = 0.5;\n'
        '\t\t} else if ("EGRESADO".equals(persona.tipo)) {\n\t\t\tfactorPlazo = 0.75;\n\t\t} else {',
    )
    bloques_if_else.append({
        "metodo": "BibliotecaService.calcularFechaLimite",
        "cambio": 'Nueva rama else if ("EGRESADO".equals(persona.tipo)) con factorPlazo = 0.75',
    })

    # Bloque if/else #3: calcularMontoMulta (factor de multa, evitando el else silencioso 1.0)
    replace_once(
        service_file,
        '\t\t} else if ("EXTERNO".equals(persona.tipo)) {\n\t\t\tfactorMulta = 2.0;\n\t\t} else {',
        '\t\t} else if ("EXTERNO".equals(persona.tipo)) {\n\t\t\tfactorMulta = 2.0;\n'
        '\t\t} else if ("EGRESADO".equals(persona.tipo)) {\n\t\t\tfactorMulta = 1.5;\n\t\t} else {',
    )
    bloques_if_else.append({
        "metodo": "BibliotecaService.calcularMontoMulta",
        "cambio": 'Nueva rama else if ("EGRESADO".equals(persona.tipo)) con factorMulta = 1.5 (antes caía en else 1.0)',
    })

    return bloques_if_else


def collect_diff_stats(original_root: Path, modified_root: Path) -> list[dict[str, object]]:
    changed_files: list[dict[str, object]] = []
    for orig_file in sorted(original_root.rglob("*.java")):
        rel = orig_file.relative_to(original_root)
        mod_file = modified_root / rel
        orig_lines = orig_file.read_text(encoding="utf-8").splitlines()
        mod_lines = mod_file.read_text(encoding="utf-8").splitlines()
        if orig_lines != mod_lines:
            diff = list(difflib.unified_diff(orig_lines, mod_lines, fromfile=str(rel), tofile=str(rel), lineterm=""))
            added = sum(1 for line in diff if line.startswith("+") and not line.startswith("+++"))
            removed = sum(1 for line in diff if line.startswith("-") and not line.startswith("---"))
            changed_files.append({
                "archivo": str(rel),
                "lineas_agregadas": added,
                "lineas_eliminadas": removed,
            })
    return changed_files


def run_scenario(name: str, applier) -> dict[str, object]:
    with tempfile.TemporaryDirectory(prefix=f"sim_{name.lower()}_") as tmp_dir:
        copy_root = Path(tmp_dir) / "bookstore"
        shutil.copytree(SRC_MAIN, copy_root)
        bloques = applier(copy_root)
        files = collect_diff_stats(SRC_MAIN, copy_root)
        return {
            "escenario": name,
            "archivos_modificados": files,
            "bloques_if_else": bloques,
        }


def count_type_conditionals_in_service() -> dict[str, int]:
    service_text = (SRC_MAIN / "service" / "BibliotecaService.java").read_text(encoding="utf-8")
    return {
        "comparaciones_insumo_tipo": len(re.findall(r"insumo\.tipo|tipoNormalizado", service_text)),
        "comparaciones_persona_tipo": len(re.findall(r"(?:persona|aportante|bibliotecario)\.tipo", service_text)),
    }


def main() -> None:
    m1 = run_scenario("M1_AUDIOLIBRO", apply_m1_audiolibro)
    m2 = run_scenario("M2_EGRESADO", apply_m2_egresado)

    def apply_both(root: Path) -> list[dict[str, str]]:
        return apply_m1_audiolibro(root) + apply_m2_egresado(root)

    combined = run_scenario("M1_Y_M2_COMBINADO", apply_both)
    base_counts = count_type_conditionals_in_service()

    print("=== SIMULACIÓN REPRODUCIBLE M1 (AUDIOLIBRO) Y M2 (EGRESADO) ===")
    print(f"Fuente analizada (intacta): {SRC_MAIN.relative_to(REPO_ROOT)}")
    print(
        f"Referencias actuales en BibliotecaService.java: "
        f"{base_counts['comparaciones_insumo_tipo']} sobre tipo de insumo, "
        f"{base_counts['comparaciones_persona_tipo']} sobre tipo de persona\n"
    )

    for res in (m1, m2, combined):
        archivos = res["archivos_modificados"]
        bloques = res["bloques_if_else"]
        total_add = sum(f["lineas_agregadas"] for f in archivos)
        total_del = sum(f["lineas_eliminadas"] for f in archivos)
        print(f"--- {res['escenario']} ---")
        print(f"Archivos modificados en src/main: {len(archivos)} (+{total_add} / -{total_del} líneas)")
        for f in archivos:
            print(f"  - {f['archivo']} (+{f['lineas_agregadas']} / -{f['lineas_eliminadas']})")
        print(f"Bloques if/else modificados en BibliotecaService: {len(bloques)}")
        for b in bloques:
            print(f"  - {b['metodo']}: {b['cambio']}")
        print()


if __name__ == "__main__":
    main()
