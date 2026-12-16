// Ocultar la página antes de guardarla en el historial y revalidar al restaurarla.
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
