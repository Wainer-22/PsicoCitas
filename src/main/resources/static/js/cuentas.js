const dialogo = document.getElementById("confirmar");

dialogo.addEventListener("show.bs.modal", evento => {
    const datos = evento.relatedTarget.dataset;
    const desactivar = datos.activa === "true";
    const formulario = dialogo.querySelector("form");
    formulario.action = datos.url;
    formulario.elements.token.value = datos.token;
    dialogo.querySelector("#titulo").textContent = desactivar ? document.body.dataset.desactivar : document.body.dataset.activar;
    dialogo.querySelector("#detalle").textContent = datos.nombre + " (" + datos.correo + ")";
    dialogo.querySelector("#aviso").textContent = desactivar
        ? document.body.dataset.avisoDesactivar
        : document.body.dataset.avisoActivar;
    const confirmar = dialogo.querySelector("[type=submit]");
    confirmar.textContent = desactivar ? document.body.dataset.siDesactivar : document.body.dataset.siActivar;
    confirmar.className = desactivar ? "btn btn-danger" : "btn btn-success";
});

dialogo.addEventListener("shown.bs.modal", () => dialogo.querySelector("[data-bs-dismiss]").focus());
