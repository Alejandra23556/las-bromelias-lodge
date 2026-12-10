document.addEventListener("DOMContentLoaded", () => {

    //Llena los datos del modal y la ruta del formulario desde el boton de la fila
    const prepararModal = (idModal, idForm) => {
        const modal = document.getElementById(idModal);
        const form = document.getElementById(idForm);
        if (!modal || !form) return;
        modal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            if (!button) return;
            form.action = button.dataset.action;
            modal.querySelectorAll("[data-campo]").forEach((campo) => {
                campo.textContent = button.dataset[campo.dataset.campo] || "—";
            });
        });
    };

    prepararModal("verificarPagoModal", "verificarPagoForm");
    prepararModal("pagoMostradorModal", "pagoMostradorForm");

    //Modal de confirmacion para check-in, check-out y cancelar
    const accionModal = document.getElementById("accionReservaModal");
    if (accionModal) {
        accionModal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            if (!button) return;
            const peligro = button.dataset.peligro === "true";
            document.getElementById("accionReservaForm").action = button.dataset.action;
            document.querySelector("#accionReservaTitle span").textContent = button.dataset.titulo;
            document.getElementById("accionReservaTexto").textContent = button.dataset.texto;
            const boton = document.getElementById("accionReservaBoton");
            boton.textContent = button.dataset.boton;
            boton.classList.toggle("btn-admin-delete", peligro);
            boton.classList.toggle("btn-custom", !peligro);
        });
    }

    //Si la reserva manual tuvo un error, se vuelve a abrir el modal con el mensaje
    const manualModal = document.getElementById("reservaManualModal");
    if (manualModal && manualModal.dataset.abrir === "true") {
        bootstrap.Modal.getOrCreateInstance(manualModal).show();
    }
});
