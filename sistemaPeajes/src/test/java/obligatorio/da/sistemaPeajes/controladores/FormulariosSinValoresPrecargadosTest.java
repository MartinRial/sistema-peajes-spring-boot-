package obligatorio.da.sistemaPeajes.controladores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class FormulariosSinValoresPrecargadosTest {

    private static final Pattern CREDENCIAL_PRECARGADA = Pattern.compile(
            "<input\\b(?=[^>]*\\bname=\"(?:cedula|contrasena)\")(?=[^>]*\\bvalue\\s*=)[^>]*>",
            Pattern.CASE_INSENSITIVE);

    @Test
    void formulariosDeLoginNoIncluyenCredencialesPrecargadas() throws IOException {
        String loginAdministrador = leerRecurso("static/usuarios/admins/login.html");
        String loginPropietario = leerRecurso("static/usuarios/propietarios/login.html");

        assertThat(loginAdministrador).contains("name=\"cedula\"", "name=\"contrasena\"");
        assertThat(loginPropietario).contains("name=\"cedula\"", "name=\"contrasena\"");
        assertFalse(CREDENCIAL_PRECARGADA.matcher(loginAdministrador).find());
        assertFalse(CREDENCIAL_PRECARGADA.matcher(loginPropietario).find());
    }

    @Test
    void formulariosAdministrativosNoPrecarganIdentificadores() throws IOException {
        String asignarBonificaciones =
                leerRecurso("static/usuarios/admins/asignar_bonificaciones.html");
        String cambiarEstado =
                leerRecurso("static/usuarios/admins/cambiar_estado_propietario.html");
        String emularTransito = leerRecurso("static/usuarios/admins/emular_transito.html");

        assertFalse(inputConValor(asignarBonificaciones, "cedulaInput"));
        assertFalse(inputConValor(cambiarEstado, "cedulaInput"));
        assertFalse(inputConValor(emularTransito, "matriculaInput"));
    }

    @Test
    void manejoDeErroresNoRegistraCuerposDeSolicitudesEnConsola() throws IOException {
        String vistaWeb = leerRecurso("static/vistaWeb.js");
        Pattern registroDeCuerpo = Pattern.compile(
                "console\\.(?:log|error|warn)\\s*\\([^\\n]*(?:urlEncodedData|\\bdata\\b|\\btext\\b)");

        assertFalse(registroDeCuerpo.matcher(vistaWeb).find());
    }

    private boolean inputConValor(String html, String id) {
        Pattern patron = Pattern.compile(
                "<input\\b(?=[^>]*\\bid=\"" + Pattern.quote(id)
                        + "\")(?=[^>]*\\bvalue\\s*=)[^>]*>",
                Pattern.CASE_INSENSITIVE);
        return patron.matcher(html).find();
    }

    private String leerRecurso(String ruta) throws IOException {
        try (InputStream recurso = getClass().getClassLoader().getResourceAsStream(ruta)) {
            if (recurso == null) {
                throw new IOException("No se encontró el recurso " + ruta);
            }
            return new String(recurso.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
