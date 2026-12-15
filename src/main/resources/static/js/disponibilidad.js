const horario = document.getElementById('horario');

function actualizar(fila) {
    const activo = fila.querySelector('[name=activo]').checked;
    if (!activo) {
        // No enviar turnos incompletos tras desactivar un día.
        const filas = [...fila.querySelectorAll('.horas')];
        for (const turno of filas) {
            const horas = [...turno.querySelectorAll('input[type=time]')];
            if (horas.some(input => !input.value)) {
                if (fila.querySelectorAll('.horas').length > 1) {
                    turno.remove();
                } else {
                    horas.forEach(input => input.value = input.defaultValue);
                }
            }
        }
    }
    const intervalos = fila.querySelectorAll('.horas');
    for (const intervalo of intervalos) {
        intervalo.hidden = !activo;
        intervalo.querySelector('.quitar').hidden = intervalos.length === 1;
        intervalo.querySelectorAll('input[type=time]').forEach(input => input.required = activo);
    }
    fila.querySelector('.agregar').hidden = !activo;
    fila.querySelector('.sin-atencion').hidden = activo;
}

for (const fila of horario.querySelectorAll('.fila-horario')) {
    actualizar(fila);
    fila.querySelector('[name=activo]').addEventListener('change', () => actualizar(fila));
    fila.addEventListener('click', evento => {
        const agregar = fila.querySelector('.agregar');
        if (evento.target === agregar) {
            const nuevo = fila.querySelector('.horas').cloneNode(true);
            nuevo.querySelectorAll('input[type=time]').forEach(input => input.value = '');
            agregar.before(nuevo);
            actualizar(fila);
            nuevo.querySelector('input[type=time]').focus();
        } else if (evento.target.matches('.quitar')) {
            evento.target.closest('.horas').remove();
            actualizar(fila);
            agregar.focus();
        }
    });
}

const avisoHorario = document.getElementById('avisoHorario');
if (avisoHorario) {
    const descartar = avisoHorario.querySelector('[value=descartar]');
    avisoHorario.addEventListener('shown.bs.modal', () => descartar.focus());
    avisoHorario.addEventListener('keydown', evento => {
        if (evento.key === 'Escape') {
            evento.preventDefault();
            descartar.click();
        }
    });
    bootstrap.Modal.getOrCreateInstance(avisoHorario).show();
}
