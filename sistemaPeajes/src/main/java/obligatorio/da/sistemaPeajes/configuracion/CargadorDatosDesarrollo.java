package obligatorio.da.sistemaPeajes.configuracion;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import excepciones.PeajeException;
import obligatorio.da.sistemaPeajes.dominio.Administrador;
import obligatorio.da.sistemaPeajes.dominio.Categoria;
import obligatorio.da.sistemaPeajes.dominio.Exonerado;
import obligatorio.da.sistemaPeajes.dominio.Frecuente;
import obligatorio.da.sistemaPeajes.dominio.Habilitado;
import obligatorio.da.sistemaPeajes.dominio.Penalizado;
import obligatorio.da.sistemaPeajes.dominio.Propietario;
import obligatorio.da.sistemaPeajes.dominio.Puesto;
import obligatorio.da.sistemaPeajes.dominio.Tarifa;
import obligatorio.da.sistemaPeajes.dominio.Vehiculo;
import obligatorio.da.sistemaPeajes.servicios.Fachada;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.stereotype.Component;

@Component
@Profile("desarrollo")
public class CargadorDatosDesarrollo implements ApplicationRunner {

    static final String ENV_ADMINISTRADOR_1 = "SISTEMA_PEAJES_DEV_ADMIN_1_PASSWORD";
    static final String ENV_ADMINISTRADOR_2 = "SISTEMA_PEAJES_DEV_ADMIN_2_PASSWORD";
    static final String ENV_PROPIETARIO_1 = "SISTEMA_PEAJES_DEV_PROPIETARIO_1_PASSWORD";
    static final String ENV_PROPIETARIO_2 = "SISTEMA_PEAJES_DEV_PROPIETARIO_2_PASSWORD";
    static final String ENV_PROPIETARIO_DESHABILITADO =
            "SISTEMA_PEAJES_DEV_PROPIETARIO_DESHABILITADO_PASSWORD";

    static final String CEDULA_ADMINISTRADOR_1 = "99000001";
    static final String CEDULA_ADMINISTRADOR_2 = "99000002";
    static final String CEDULA_PROPIETARIO_1 = "99000011";
    static final String CEDULA_PROPIETARIO_2 = "99000012";
    static final String CEDULA_PROPIETARIO_DESHABILITADO = "99000013";

    private static final List<String> VARIABLES_CONTRASENA = List.of(
            ENV_ADMINISTRADOR_1,
            ENV_ADMINISTRADOR_2,
            ENV_PROPIETARIO_1,
            ENV_PROPIETARIO_2,
            ENV_PROPIETARIO_DESHABILITADO);

    private final ConfigurableEnvironment environment;

    public CargadorDatosDesarrollo(ConfigurableEnvironment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        CredencialesDesarrollo credenciales = validarConfiguracion();
        cargarDatos(Fachada.getInstancia(), credenciales);
    }

    private CredencialesDesarrollo validarConfiguracion() {
        Map<String, String> valores = new LinkedHashMap<>();
        Map<String, Object> variablesDeEntorno = environment.getSystemEnvironment();
        for (String variable : VARIABLES_CONTRASENA) {
            Object valor = variablesDeEntorno.get(variable);
            if (valor instanceof String contrasena && !contrasena.isBlank()) {
                valores.put(variable, contrasena);
            }
        }

        List<String> faltantes = VARIABLES_CONTRASENA.stream()
                .filter(variable -> !valores.containsKey(variable))
                .toList();
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException(
                    "El perfil desarrollo requiere estas variables de entorno: "
                            + String.join(", ", faltantes));
        }

        Map<String, List<String>> variablesPorContrasena = new LinkedHashMap<>();
        for (String variable : VARIABLES_CONTRASENA) {
            variablesPorContrasena
                    .computeIfAbsent(valores.get(variable), ignorada -> new ArrayList<>())
                    .add(variable);
        }
        List<String> variablesDuplicadas = variablesPorContrasena.values().stream()
                .filter(variables -> variables.size() > 1)
                .flatMap(List::stream)
                .toList();
        if (!variablesDuplicadas.isEmpty()) {
            throw new IllegalStateException(
                    "Cada cuenta de desarrollo debe tener una contraseña distinta. "
                            + "Revise estas variables de entorno: "
                            + String.join(", ", variablesDuplicadas));
        }

        return new CredencialesDesarrollo(
                valores.get(ENV_ADMINISTRADOR_1),
                valores.get(ENV_ADMINISTRADOR_2),
                valores.get(ENV_PROPIETARIO_1),
                valores.get(ENV_PROPIETARIO_2),
                valores.get(ENV_PROPIETARIO_DESHABILITADO));
    }

    private void cargarDatos(Fachada fachada, CredencialesDesarrollo credenciales)
            throws PeajeException {
        fachada.agregarAdministrador(new Administrador(
                CEDULA_ADMINISTRADOR_1,
                credenciales.administrador1(),
                "Administrador sintetico 1"));
        fachada.agregarAdministrador(new Administrador(
                CEDULA_ADMINISTRADOR_2,
                credenciales.administrador2(),
                "Administrador sintetico 2"));

        Propietario propietario1 = new Propietario(
                CEDULA_PROPIETARIO_1,
                credenciales.propietario1(),
                "Propietario sintetico 1",
                2_000.0,
                500.0);
        fachada.agregarPropietario(propietario1);
        fachada.cambiarEstadoPropietario(propietario1, new Penalizado());
        fachada.cambiarEstadoPropietario(propietario1, new Habilitado());

        Propietario propietario2 = new Propietario(
                CEDULA_PROPIETARIO_2,
                credenciales.propietario2(),
                "Propietario sintetico 2",
                1_500.0,
                300.0);
        fachada.agregarPropietario(propietario2);

        Propietario propietarioDeshabilitado = new Propietario(
                CEDULA_PROPIETARIO_DESHABILITADO,
                credenciales.propietarioDeshabilitado(),
                "Propietario sintetico deshabilitado",
                1_000.0,
                200.0);
        propietarioDeshabilitado.deshabilitar();
        fachada.agregarPropietario(propietarioDeshabilitado);

        Categoria categoriaA = new Categoria("A (Auto)");
        Categoria categoriaB = new Categoria("B (Camioneta)");
        Categoria categoriaC = new Categoria("C (Camion)");

        Vehiculo vehiculo1 = new Vehiculo("DEV-A-001", "Modelo sintetico A1", "Blanco", categoriaA);
        Vehiculo vehiculo2 = new Vehiculo("DEV-A-002", "Modelo sintetico A2", "Negro", categoriaA);
        Vehiculo vehiculo3 = new Vehiculo("DEV-B-001", "Modelo sintetico B1", "Azul", categoriaB);
        Vehiculo vehiculo4 = new Vehiculo("DEV-B-002", "Modelo sintetico B2", "Rojo", categoriaB);
        Vehiculo vehiculo5 = new Vehiculo("DEV-B-003", "Modelo sintetico B3", "Gris", categoriaB);
        Vehiculo vehiculo6 = new Vehiculo("DEV-C-001", "Modelo sintetico C1", "Blanco", categoriaC);
        Vehiculo vehiculo7 = new Vehiculo("DEV-C-002", "Modelo sintetico C2", "Verde", categoriaC);
        Vehiculo vehiculo8 = new Vehiculo("DEV-B-004", "Modelo sintetico B4", "Negro", categoriaB);
        Vehiculo vehiculo9 = new Vehiculo("DEV-A-003", "Modelo sintetico A3", "Plata", categoriaA);

        fachada.agregarVehiculo(vehiculo1, propietario1);
        fachada.agregarVehiculo(vehiculo2, propietario1);
        fachada.agregarVehiculo(vehiculo3, propietario1);
        fachada.agregarVehiculo(vehiculo4, propietario2);
        fachada.agregarVehiculo(vehiculo5, propietario2);
        fachada.agregarVehiculo(vehiculo6, propietario2);
        fachada.agregarVehiculo(vehiculo7, propietario2);
        fachada.agregarVehiculo(vehiculo8, propietarioDeshabilitado);
        fachada.agregarVehiculo(vehiculo9, propietarioDeshabilitado);

        Puesto puestoNorte = new Puesto("Puesto sintetico 101 - Norte", "Ruta sintetica 101");
        puestoNorte.getTarifas().add(new Tarifa(120.0, categoriaA));
        puestoNorte.getTarifas().add(new Tarifa(180.0, categoriaB));
        puestoNorte.getTarifas().add(new Tarifa(280.0, categoriaC));
        fachada.agregarPuesto(puestoNorte);

        Puesto puestoSur = new Puesto("Puesto sintetico 102 - Sur", "Ruta sintetica 102");
        puestoSur.getTarifas().add(new Tarifa(144.0, categoriaA));
        puestoSur.getTarifas().add(new Tarifa(216.0, categoriaB));
        puestoSur.getTarifas().add(new Tarifa(336.0, categoriaC));
        fachada.agregarPuesto(puestoSur);

        Puesto puestoCentro = new Puesto("Puesto sintetico 103 - Centro", "Ruta sintetica 103");
        puestoCentro.getTarifas().add(new Tarifa(108.0, categoriaA));
        puestoCentro.getTarifas().add(new Tarifa(162.0, categoriaB));
        puestoCentro.getTarifas().add(new Tarifa(252.0, categoriaC));
        fachada.agregarPuesto(puestoCentro);

        fachada.asignarBonificacion(propietario1, puestoNorte, new Exonerado());
        fachada.asignarBonificacion(propietario1, puestoSur, new Frecuente());
        fachada.asignarBonificacion(propietario2, puestoNorte, new Frecuente());

        fachada.registrarTransito(puestoNorte, vehiculo1, propietario1, fecha("2025-11-15T08:30:00Z"));
        fachada.registrarTransito(puestoSur, vehiculo1, propietario1, fecha("2025-11-16T14:15:00Z"));
        fachada.registrarTransito(puestoCentro, vehiculo2, propietario1, fecha("2025-11-17T10:00:00Z"));
        fachada.registrarTransito(puestoNorte, vehiculo3, propietario1, fecha("2025-11-18T16:45:00Z"));
        fachada.registrarTransito(puestoNorte, vehiculo4, propietario2, fecha("2025-11-15T09:00:00Z"));
        fachada.registrarTransito(puestoSur, vehiculo5, propietario2, fecha("2025-11-16T11:30:00Z"));
        fachada.registrarTransito(puestoCentro, vehiculo6, propietario2, fecha("2025-11-17T13:20:00Z"));
        fachada.registrarTransito(puestoNorte, vehiculo7, propietario2, fecha("2025-11-18T15:00:00Z"));
    }

    private Date fecha(String instante) {
        return Date.from(Instant.parse(instante));
    }

    private record CredencialesDesarrollo(
            String administrador1,
            String administrador2,
            String propietario1,
            String propietario2,
            String propietarioDeshabilitado) {

        @Override
        public String toString() {
            return "CredencialesDesarrollo[REDACTED]";
        }
    }
}
