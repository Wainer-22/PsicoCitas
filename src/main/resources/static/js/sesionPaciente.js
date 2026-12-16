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
