const conflictos = document.getElementById('conflictos');
if (conflictos) {
    const volver = document.querySelector('[data-bs-target="#conflictos"]');
    conflictos.addEventListener('hidden.bs.modal', () => volver.focus());
    bootstrap.Modal.getOrCreateInstance(conflictos).show();
}
