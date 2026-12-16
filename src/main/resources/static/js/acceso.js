// Relacionar los errores devueltos por el servidor con sus campos.
const formularioPaciente = document.querySelector(".formulario-perfil, .registro form");
if (formularioPaciente) {
    for (const aviso of formularioPaciente.querySelectorAll(".error-campo, small[role=alert], #errorClave")) {
        const campo = aviso.dataset.campo
            ? document.getElementById(aviso.dataset.campo)
            : aviso.parentElement.querySelector("label")?.control;
        if (!campo) continue;
        aviso.id ||= "error-" + campo.id;
        const ayuda = campo.getAttribute("aria-describedby");
        campo.setAttribute("aria-invalid", "true");
        campo.setAttribute("aria-describedby", [ayuda, aviso.id].filter(Boolean).join(" "));
        campo.addEventListener("input", () => {
            aviso.hidden = true;
            campo.removeAttribute("aria-invalid");
            if (ayuda) campo.setAttribute("aria-describedby", ayuda);
            else campo.removeAttribute("aria-describedby");
        }, { once: true });
    }
    const error = formularioPaciente.querySelector('[aria-invalid="true"], .alert[role=alert]');
    if (error) {
        if (error.matches(".alert")) error.tabIndex = -1;
        error.focus();
    }
}

document.querySelectorAll(".mostrar").forEach(boton => {
    const campo = document.getElementById(boton.getAttribute("aria-controls"));
    boton.hidden = false;
    function cambiarVisibilidad(mostrar) {
        campo.type = mostrar ? "text" : "password";
        boton.textContent = mostrar ? document.body.dataset.ocultar : document.body.dataset.ver;
        const etiqueta = campo.labels[0]?.textContent.trim().toLowerCase() || document.body.dataset.clave.toLowerCase();
        boton.setAttribute("aria-label", (mostrar ? document.body.dataset.ocultar + " " : document.body.dataset.mostrar + " ") + etiqueta);
    }
    boton.addEventListener("click", () => cambiarVisibilidad(campo.type === "password"));
    window.addEventListener("pagehide", () => {
        cambiarVisibilidad(false);
        campo.value = "";
        campo.setCustomValidity("");
    });
});

const confirmacion = document.getElementById("confirmacion");
if (confirmacion) {
    const contrasena = document.getElementById("contrasena");
    function validarClaves() {
        if (confirmacion.closest(".formulario-perfil")) {
            confirmacion.required = contrasena.value.length > 0;
        }
        const coinciden = contrasena.value === confirmacion.value;
        confirmacion.setCustomValidity(coinciden ? "" : document.body.dataset.lasContrasenasDebenCoincidir);
    }
    contrasena.addEventListener("input", validarClaves);
    confirmacion.addEventListener("input", validarClaves);
}
