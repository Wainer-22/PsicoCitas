const consulta = document.querySelector(".consulta-reserva");
if (consulta) {
    const selector = consulta.elements.idPsicologo;
    const estrecha = window.matchMedia("(max-width: 760px)");
    function ajustarNombres() {
        for (const opcion of selector.options) {
            opcion.label = estrecha.matches ? opcion.dataset.nombre : opcion.text;
        }
    }
    ajustarNombres();
    estrecha.addEventListener("change", ajustarNombres);
    selector.addEventListener("change", () => consulta.requestSubmit());
    window.addEventListener("pageshow", () => consulta.reset());
}

const seleccion = document.querySelector(".seleccion-reserva");
const continuar = seleccion?.querySelector("button");
if (continuar) {
    function actualizarSeleccion() {
        continuar.disabled = !seleccion.elements.hora.value || !seleccion.elements.modalidad.value;
    }
    seleccion.addEventListener("change", actualizarSeleccion);
    window.addEventListener("pageshow", actualizarSeleccion);
    actualizarSeleccion();
}

const confirmar = document.querySelector(".revision-reserva form");
if (confirmar) {
    confirmar.addEventListener("submit", () => {
        confirmar.querySelector("button").disabled = true;
    });
}

const resultado = document.querySelector(".resultado-reserva");
if (resultado?.showModal) {
    resultado.removeAttribute("open");
    resultado.showModal();
    resultado.addEventListener("close", () => resultado.show());
}
