document.querySelectorAll(".mostrar").forEach(boton => {
    const campo = document.getElementById(boton.getAttribute("aria-controls"));
    boton.hidden = false;
    boton.addEventListener("click", () => {
        const mostrar = campo.type === "password";
        campo.type = mostrar ? "text" : "password";
        boton.textContent = mostrar ? "Ocultar" : "Ver";
        const etiqueta = campo.labels[0]?.textContent.trim().toLowerCase() || "contraseña";
        boton.setAttribute("aria-label", (mostrar ? "Ocultar " : "Mostrar ") + etiqueta);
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
        confirmacion.setCustomValidity(coinciden ? "" : "Las contraseñas deben coincidir.");
    }
    contrasena.addEventListener("input", validarClaves);
    confirmacion.addEventListener("input", validarClaves);
}
