const eliminarEspecialidad = document.getElementById("eliminarEspecialidad");

eliminarEspecialidad.addEventListener("show.bs.modal", evento => {
    const datos = evento.relatedTarget.dataset;
    const formulario = eliminarEspecialidad.querySelector("form");
    formulario.elements.idEspecialidad.value = datos.id;
    formulario.elements.token.value = datos.token;
    formulario.querySelector("strong").textContent = datos.nombre;
});

eliminarEspecialidad.addEventListener("shown.bs.modal", () => {
    eliminarEspecialidad.querySelector("[data-bs-dismiss]").focus();
});
