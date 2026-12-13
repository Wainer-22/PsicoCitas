const cambio = document.querySelector(".nueva-hora");
if (cambio) {
    function actualizarCambio() {
        cambio.querySelector("button").disabled = !cambio.querySelector("input[name=hora]:checked");
    }
    cambio.addEventListener("change", actualizarCambio);
    window.addEventListener("pageshow", actualizarCambio);
    actualizarCambio();
}

for (const formulario of document.querySelectorAll(".gestion-citas form[method=post]")) {
    formulario.addEventListener("submit", () => {
        formulario.querySelector("button[type=submit]").disabled = true;
    });
}

const confirmacion = document.querySelector(".resultado-reserva");
if (confirmacion?.showModal) {
    confirmacion.removeAttribute("open");
    confirmacion.showModal();
    confirmacion.addEventListener("close", () => confirmacion.show());
}
