#!/usr/bin/env bash
# Escribe la cobertura de JaCoCo en el resumen de la ejecución de GitHub Actions.
# Uso: bash .github/scripts/jacoco-summary.sh <ruta/a/jacoco.csv> "<título>"
# Columnas del CSV de JaCoCo: GRUPO,PAQUETE,CLASE,INSTR_PERDIDAS,INSTR_CUBIERTAS,RAMAS_PERDIDAS,RAMAS_CUBIERTAS,LINEAS_PERDIDAS,LINEAS_CUBIERTAS,...
set -euo pipefail

csv="${1:?Falta la ruta del jacoco.csv}"
title="${2:-Cobertura (JaCoCo)}"
out="${GITHUB_STEP_SUMMARY:-/dev/stdout}"

if [ ! -f "$csv" ]; then
  {
    echo "### ${title}"
    echo
    echo "No se generó el reporte de JaCoCo (revisa si fallaron las pruebas)."
  } >> "$out"
  exit 0
fi

awk -F, -v title="$title" '
  NR > 1 { im += $4; ic += $5; bm += $6; bc += $7; lm += $8; lc += $9 }
  function pct(c, m) { return (c + m > 0) ? 100 * c / (c + m) : 0 }
  END {
    printf "### %s\n\n", title
    printf "| Métrica | Cubierto | Total | Cobertura |\n|---|---:|---:|---:|\n"
    printf "| Líneas | %d | %d | %.1f%% |\n", lc, lc + lm, pct(lc, lm)
    printf "| Ramas | %d | %d | %.1f%% |\n", bc, bc + bm, pct(bc, bm)
    printf "| Instrucciones | %d | %d | %.1f%% |\n", ic, ic + im, pct(ic, im)
    printf "\nEl reporte HTML completo está en los *artifacts* de esta ejecución.\n"
  }' "$csv" >> "$out"
