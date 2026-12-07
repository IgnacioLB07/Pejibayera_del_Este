document.addEventListener("DOMContentLoaded", function () {
    const archivoImagen = document.getElementById("imagenFile");
    const vistaPrevia = document.getElementById("vistaPrevia");
    const btnLimpiar = document.getElementById("btnLimpiarProducto");

    // Vista previa y validación de la imagen seleccionada.
    if (archivoImagen && vistaPrevia) {
        archivoImagen.addEventListener("change", function () {
            const archivo = this.files[0];
            if (!archivo) {
                return;
            }

            const formatos = ["image/jpeg", "image/png"];
            if (!formatos.includes(archivo.type)) {
                alert("Seleccione una imagen JPG o PNG.");
                this.value = "";
                return;
            }

            if (archivo.size > 2 * 1024 * 1024) {
                alert("La imagen no puede superar los 2 MB.");
                this.value = "";
                return;
            }

            vistaPrevia.src = URL.createObjectURL(archivo);
            vistaPrevia.style.display = "block";
        });
    }

    // Carga los datos de un producto en el formulario para editarlo.
    document.querySelectorAll(".btn-editar").forEach(function (boton) {
        boton.addEventListener("click", function () {
            document.getElementById("idProducto").value = this.dataset.id;
            document.getElementById("nombre").value = this.dataset.nombre;
            document.getElementById("detalle").value = this.dataset.detalle;
            document.getElementById("precio").value = this.dataset.precio;
            document.getElementById("existencias").value = this.dataset.existencias;
            document.getElementById("idCategoria").value = this.dataset.categoria;

            const empresa = document.getElementById("idEmpresa");
            if (empresa) {
                empresa.value = this.dataset.empresa;
            }

            document.getElementById("tituloFormulario").textContent = "Editar producto";
            document.getElementById("btnGuardar").textContent = "Actualizar producto";

            const imagen = this.dataset.imagen;
            const imagenActual = document.getElementById("imagenActual");
            if (imagen && imagen !== "null") {
                vistaPrevia.src = imagen;
                vistaPrevia.style.display = "block";
                if (imagenActual) {
                    imagenActual.textContent =
                        "Imagen actual. Puede seleccionar otra para reemplazarla.";
                }
            } else {
                if (vistaPrevia) {
                    vistaPrevia.style.display = "none";
                }
                if (imagenActual) {
                    imagenActual.textContent =
                        "Este producto todavía no tiene imagen.";
                }
            }

            document.getElementById("formProducto").scrollIntoView({
                behavior: "smooth"
            });
        });
    });

    if (btnLimpiar) {
        btnLimpiar.addEventListener("click", limpiarFormulario);
    }
});

function limpiarFormulario() {
    const form = document.getElementById("formProducto");
    const vistaPrevia = document.getElementById("vistaPrevia");
    const imagenActual = document.getElementById("imagenActual");

    if (form) {
        form.reset();
    }
    document.getElementById("idProducto").value = "";
    document.getElementById("tituloFormulario").textContent = "Agregar producto";
    document.getElementById("btnGuardar").textContent = "Guardar producto";

    if (vistaPrevia) {
        vistaPrevia.style.display = "none";
        vistaPrevia.src = "";
    }
    if (imagenActual) {
        imagenActual.textContent = "";
    }
}