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
