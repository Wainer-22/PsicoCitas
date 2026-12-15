const filtros = document.getElementById("filtros");
const exportar = document.getElementById("exportar");
const dialogo = document.getElementById("opcionesReporte");
const tabla = document.getElementById("citasReporte");

function pedirActualizacion() {
    exportar.disabled = true;
    document.getElementById("cambios").hidden = false;
    const resultado = document.getElementById("resultado");
    if (resultado) resultado.hidden = true;
}

filtros.addEventListener("input", pedirActualizacion);
filtros.addEventListener("change", pedirActualizacion);

// Conservar las comillas y evitar que Excel interprete nombres como fórmulas.
function celdaCsv(celda) {
    const texto = celda.textContent.trim();
    const valor = /^[=+\-@＝＋－＠]/u.test(texto) ? "'" + texto : texto;
    return '"' + valor.replaceAll('"', '""') + '"';
}

if (dialogo) {
    dialogo.addEventListener("shown.bs.modal", () => document.getElementById("csv").focus());

    document.getElementById("csv").addEventListener("click", () => {
        if (exportar.disabled) return;
        const filas = Array.from(tabla.rows, fila => Array.from(fila.cells, celdaCsv).join(","));
        const archivo = new Blob(["\uFEFF", filas.join("\r\n")], {type: "text/csv;charset=utf-8"});
        const enlace = document.createElement("a");
        enlace.href = URL.createObjectURL(archivo);
        enlace.download = "reporte_citas_psicocitas.csv";
        enlace.click();
        setTimeout(() => URL.revokeObjectURL(enlace.href), 1000);
    });

    document.getElementById("imprimir").addEventListener("click", () => {
        if (exportar.disabled) return;
        dialogo.addEventListener("hidden.bs.modal", () => window.print(), {once: true});
        bootstrap.Modal.getInstance(dialogo).hide();
    });
}
