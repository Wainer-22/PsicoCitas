// Escape deja la confirmación en la página sin bloquear el menú.
const resultadoCita = document.querySelector("dialog.resultado-reserva");
if (resultadoCita?.showModal) {
    resultadoCita.removeAttribute("open");
    resultadoCita.showModal();
    resultadoCita.addEventListener("close", () => {
        resultadoCita.show();
        resultadoCita.querySelector("a").focus();
    }, { once: true });
}

// Al volver desde el historial, comprobar la sesión antes de mostrar los datos.
window.addEventListener("pagehide", (evento) => {
    if (evento.persisted) {
        document.body.hidden = true;
    }
});

window.addEventListener("pageshow", (evento) => {
    if (evento.persisted) {
        window.location.reload();
    }
});
