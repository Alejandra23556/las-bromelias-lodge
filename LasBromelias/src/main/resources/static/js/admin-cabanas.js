document.addEventListener("DOMContentLoaded", () => {
    const modal = document.getElementById("cabanaModal");
    const form = document.getElementById("cabanaForm");
    const imageInput = document.getElementById("cabanaImagen");
    const previewWrap = document.getElementById("cabanaPreviewWrap");
    const preview = document.getElementById("cabanaPreview");
    if (modal && form) {
        modal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            if (!button) return;

            form.reset();
            document.getElementById("cabanaId").value = "";
            document.getElementById("cabanaFotoUrl").value = "";
            const editando = button.dataset.mode === "editar";
            document.getElementById("cabanaModalTitle").textContent = editando
                ? (modal.dataset.tituloEditar || "Editar cabaña")
                : (modal.dataset.tituloCrear || "Agregar cabaña");

            if (editando) {
                document.getElementById("cabanaId").value = button.dataset.id || "";
                document.getElementById("cabanaNombre").value = button.dataset.nombre || "";
                document.getElementById("cabanaDescripcion").value = button.dataset.descripcion || "";
                document.getElementById("cabanaHabitaciones").value = button.dataset.habitaciones || "";
                document.getElementById("cabanaCamas").value = button.dataset.camas || "";
                document.getElementById("cabanaCapacidad").value = button.dataset.capacidad || "";
                document.getElementById("cabanaPrecioCrc").value = button.dataset.precioCrc || "";
                document.getElementById("cabanaPrecioUsd").value = button.dataset.precioUsd || "";
                document.getElementById("cabanaEstado").value = button.dataset.estado || "ACTIVA";
                document.getElementById("cabanaFotoUrl").value = button.dataset.foto || "";
                if (button.dataset.foto) {
                    preview.src = button.dataset.foto;
                    previewWrap.classList.remove("d-none");
                } else {
                    previewWrap.classList.add("d-none");
                }
            } else {
                document.getElementById("cabanaEstado").value = "ACTIVA";
                previewWrap.classList.add("d-none");
            }
        });
    }

    if (imageInput && preview) {
        imageInput.addEventListener("change", () => {
            const file = imageInput.files && imageInput.files[0];
            if (!file) return;
            preview.src = URL.createObjectURL(file);
            previewWrap.classList.remove("d-none");
        });
    }

    const deleteModal = document.getElementById("eliminarCabanaModal");
    if (deleteModal) {
        deleteModal.addEventListener("show.bs.modal", (event) => {
            const button = event.relatedTarget;
            document.getElementById("cabanaEliminarId").value = button.dataset.id;
            document.getElementById("cabanaEliminarNombre").textContent = button.dataset.nombre;
        });
    }
});
