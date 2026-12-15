const rolUsuario = document.getElementById("rol");

function mostrarPerfil() {
    document.querySelectorAll("[data-rol]").forEach(grupo => {
        const visible = grupo.dataset.rol === rolUsuario.value;
        grupo.hidden = !visible;
        grupo.disabled = !visible;
        grupo.querySelector("[data-obligatorio]").required = visible;
    });
}

rolUsuario.addEventListener("change", mostrarPerfil);
window.addEventListener("pageshow", mostrarPerfil);
mostrarPerfil();

const principal = document.getElementById("idEspecialidad");
function actualizarAdicionales() {
    document.querySelectorAll(".opciones-extra input[type=checkbox]").forEach(campo => {
        const esPrincipal = campo.value === principal.value;
        if (esPrincipal) campo.checked = false;
        campo.disabled = esPrincipal;
        campo.closest("label").hidden = esPrincipal;
    });
}
principal.addEventListener("change", actualizarAdicionales);
window.addEventListener("pageshow", actualizarAdicionales);
actualizarAdicionales();
