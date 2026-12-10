document.addEventListener("DOMContentLoaded", () => {
    const modal = document.getElementById("usuarioModal");
    const form = document.getElementById("usuarioForm");
    const rolesError = document.getElementById("rolesError");

    if (modal && form) {
        modal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            if (!button) return;

            form.reset();
            rolesError.classList.add("d-none");
            const editando = button.dataset.mode === "editar";
            document.getElementById("usuarioModalTitle").textContent = editando
                ? (modal.dataset.tituloEditar || "Editar usuario")
                : (modal.dataset.tituloCrear || "Agregar usuario");
            document.getElementById("usuarioId").value = editando ? button.dataset.id || "" : "";
            document.getElementById("usuarioUsername").value = editando ? button.dataset.username || "" : "";
            document.getElementById("usuarioCorreo").value = editando ? button.dataset.correo || "" : "";
            document.getElementById("usuarioTelefono").value = editando ? button.dataset.telefono || "" : "";

            const password = document.getElementById("usuarioPassword");
            password.value = "";
            password.required = !editando;
            password.placeholder = editando
                ? (modal.dataset.passwordEditar || "Dejar vacío para conservar la actual")
                : (modal.dataset.passwordCrear || "Contraseña inicial");
            document.getElementById("usuarioPasswordHelp").textContent = editando
                ? "Si escribes una contraseña nueva, se codificará antes de guardarla."
                : "La contraseña se guardará codificada.";

            const activo = document.getElementById("usuarioActivo");
            activo.checked = editando ? button.dataset.activo === "true" : true;
            activo.disabled = !editando;

            const rolesActuales = editando ? (button.dataset.rolesIds || "").split(",") : [];
            document.querySelectorAll(".rol-checkbox").forEach((checkbox) => {
                checkbox.checked = editando
                    ? rolesActuales.includes(checkbox.value)
                    : checkbox.dataset.roleName === "USER";
            });
        });

        form.addEventListener("submit", (event) => {
            const hayRol = [...form.querySelectorAll(".rol-checkbox")].some((checkbox) => checkbox.checked);
            rolesError.classList.toggle("d-none", hayRol);
            if (!hayRol) {
                event.preventDefault();
            }
        });
    }

    const deleteModal = document.getElementById("eliminarUsuarioModal");
    if (deleteModal) {
        deleteModal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            document.getElementById("usuarioEliminarId").value = button.dataset.id;
            document.getElementById("usuarioEliminarNombre").textContent = button.dataset.username;
        });
    }
});
