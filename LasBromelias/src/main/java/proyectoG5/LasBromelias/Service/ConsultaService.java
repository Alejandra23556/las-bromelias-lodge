package proyectoG5.LasBromelias.Service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectoG5.LasBromelias.Domain.Consulta;
import proyectoG5.LasBromelias.Repository.ConsultaRepository;

@Service
@RequiredArgsConstructor
public class ConsultaService {

    private final ConsultaRepository consultaRepository;

    @Transactional
    public Consulta guardar(Consulta consulta) {
        if (consulta == null) {
            throw new IllegalArgumentException("Debe completar el formulario de contacto.");
        }

        consulta.setNombre(limpiar(consulta.getNombre(), "El nombre es obligatorio."));
        consulta.setCorreo(limpiar(consulta.getCorreo(), "El correo electrónico es obligatorio.").toLowerCase());
        consulta.setAsunto(limpiar(consulta.getAsunto(), "El asunto es obligatorio."));
        consulta.setMensaje(limpiar(consulta.getMensaje(), "El mensaje es obligatorio."));

        if (!consulta.getCorreo().contains("@")) {
            throw new IllegalArgumentException("Ingrese un correo electrónico válido.");
        }
        if (consulta.getNombre().length() > 100) {
            throw new IllegalArgumentException("El nombre no puede superar los 100 caracteres.");
        }
        if (consulta.getCorreo().length() > 150) {
            throw new IllegalArgumentException("El correo no puede superar los 150 caracteres.");
        }
        if (consulta.getAsunto().length() > 150) {
            throw new IllegalArgumentException("El asunto no puede superar los 150 caracteres.");
        }

        consulta.setId(null);
        consulta.setFecha(LocalDateTime.now());
        return consultaRepository.save(consulta);
    }

    private String limpiar(String valor, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensajeError);
        }
        return valor.trim();
    }
}
