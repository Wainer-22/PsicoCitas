const dialogo = document.getElementById("confirmar");

dialogo.addEventListener("show.bs.modal", evento => {
    const datos = evento.relatedTarget.dataset;
    const desactivar = datos.activa === "true";
    const formulario = dialogo.querySelector("form");
    formulario.action = datos.url;
    formulario.elements.token.value = datos.token;
    dialogo.querySelector("#titulo").textContent = desactivar ? "¿Desactivar cuenta?" : "¿Activar cuenta?";
    dialogo.querySelector("#detalle").textContent = datos.nombre + " (" + datos.correo + ")";
    dialogo.querySelector("#aviso").textContent = desactivar
        ? "Se cerrarán todas las sesiones y se impedirá el acceso. El historial se conservará."
        : "La persona podrá volver a iniciar sesión con su contraseña y consultar su historial.";
    const confirmar = dialogo.querySelector("[type=submit]");
    confirmar.textContent = desactivar ? "Sí, desactivar" : "Sí, activar";
    confirmar.className = desactivar ? "btn btn-danger" : "btn btn-success";
});

dialogo.addEventListener("shown.bs.modal", () => dialogo.querySelector("[data-bs-dismiss]").focus());
