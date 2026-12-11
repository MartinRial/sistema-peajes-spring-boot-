package obligatorio.da.sistemaPeajes.configuracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import excepciones.PeajeException;
import obligatorio.da.sistemaPeajes.dominio.Administrador;
import obligatorio.da.sistemaPeajes.dominio.Propietario;
import obligatorio.da.sistemaPeajes.dominio.Puesto;
import obligatorio.da.sistemaPeajes.dominio.Vehiculo;
import obligatorio.da.sistemaPeajes.servicios.Fachada;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("default")
class CargadorDatosDesarrolloTest {

    private static final String SECRETO_ADMINISTRADOR_1 = secretoSintetico();
    private static final String SECRETO_ADMINISTRADOR_2 = secretoSintetico();
    private static final String SECRETO_PROPIETARIO_1 = secretoSintetico();
    private static final String SECRETO_PROPIETARIO_2 = secretoSintetico();
    private static final String SECRETO_PROPIETARIO_DESHABILITADO = secretoSintetico();

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Environment environment;

    @Test
    void elPerfilPredeterminadoNoRegistraElCargador() {
        assertFalse(environment.acceptsProfiles(org.springframework.core.env.Profiles.of("desarrollo")));
        assertFalse(applicationContext.containsBean("cargadorDatosDesarrollo"));
    }

    @Test
    void elArranquePredeterminadoNoRegistraLasCuentasSinteticasDeDesarrollo() {
        Fachada fachada = Fachada.getInstancia();

        assertThat(fachada.getPropietarios()).isEmpty();
        assertThat(fachada.getPuestos()).isEmpty();

        assertThrows(PeajeException.class,
                () -> fachada.loginAdministrador(
                        CargadorDatosDesarrollo.CEDULA_ADMINISTRADOR_1,
                        SECRETO_ADMINISTRADOR_1));
        assertThrows(PeajeException.class,
                () -> fachada.loginAdministrador(
                        CargadorDatosDesarrollo.CEDULA_ADMINISTRADOR_2,
                        SECRETO_ADMINISTRADOR_2));
        assertThrows(PeajeException.class,
                () -> fachada.loginPropietario(
                        CargadorDatosDesarrollo.CEDULA_PROPIETARIO_1,
                        SECRETO_PROPIETARIO_1));
        assertThrows(PeajeException.class,
                () -> fachada.loginPropietario(
                        CargadorDatosDesarrollo.CEDULA_PROPIETARIO_2,
                        SECRETO_PROPIETARIO_2));
        assertThrows(PeajeException.class,
                () -> fachada.loginPropietario(
                        CargadorDatosDesarrollo.CEDULA_PROPIETARIO_DESHABILITADO,
                        SECRETO_PROPIETARIO_DESHABILITADO));
    }

    @Test
    void registraElCargadorAlActivarElPerfilDesarrollo() {
        try (MockedStatic<Fachada> fachadaEstatica = mockStatic(Fachada.class)) {
            Fachada fachada = mock(Fachada.class);
            fachadaEstatica.when(Fachada::getInstancia).thenReturn(fachada);

            contextoConVariables(propiedadesValidas()).run(contexto -> {
                assertThat(contexto).hasSingleBean(CargadorDatosDesarrollo.class);

                ApplicationArguments argumentos = new DefaultApplicationArguments(new String[0]);
                contexto.getBean(CargadorDatosDesarrollo.class).run(argumentos);

                fachadaEstatica.verify(() -> Fachada.getInstancia(), times(1));
                verify(fachada, times(2)).agregarAdministrador(any(Administrador.class));
                verify(fachada, times(3)).agregarPropietario(any(Propietario.class));
                verify(fachada, times(9)).agregarVehiculo(any(Vehiculo.class), any(Propietario.class));
                verify(fachada, times(3)).agregarPuesto(any(Puesto.class));
                verify(fachada, times(3)).asignarBonificacion(
                        any(Propietario.class), any(Puesto.class), any());
                verify(fachada, times(8)).registrarTransito(
                        any(Puesto.class), any(Vehiculo.class), any(Propietario.class), any(Date.class));
            });
        }
    }

    @Test
    void rechazaConfiguracionIncompletaAntesDeModificarLaFachada() {
        String secretoValido = secretoSintetico();
        Map<String, Object> variables = propiedadesValidas();
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1, secretoValido);
        variables.put(CargadorDatosDesarrollo.ENV_PROPIETARIO_DESHABILITADO, "");

        try (MockedStatic<Fachada> fachadaEstatica = mockStatic(Fachada.class)) {
            Fachada fachada = mock(Fachada.class);
            fachadaEstatica.when(Fachada::getInstancia).thenReturn(fachada);

            contextoConVariables(variables).run(contexto -> {
                CargadorDatosDesarrollo cargador = contexto.getBean(CargadorDatosDesarrollo.class);
                IllegalStateException error = assertThrows(
                        IllegalStateException.class,
                        () -> cargador.run(new DefaultApplicationArguments(new String[0])));

                assertThat(error.getMessage())
                        .contains(CargadorDatosDesarrollo.ENV_PROPIETARIO_DESHABILITADO)
                        .doesNotContain(secretoValido);
                assertNoContieneSecretos(error.getMessage(), variables);
                verifyNoInteractions(fachada);
                fachadaEstatica.verifyNoInteractions();
            });
        }
    }

    @Test
    void rechazaSecretosReutilizadosEntreCuentasAntesDeModificarLaFachada() {
        String secretoDuplicado = secretoSintetico();
        Map<String, Object> variables = propiedadesValidas();
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1, secretoDuplicado);
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_2, secretoDuplicado);

        try (MockedStatic<Fachada> fachadaEstatica = mockStatic(Fachada.class)) {
            Fachada fachada = mock(Fachada.class);
            fachadaEstatica.when(Fachada::getInstancia).thenReturn(fachada);

            contextoConVariables(variables).run(contexto -> {
                CargadorDatosDesarrollo cargador = contexto.getBean(CargadorDatosDesarrollo.class);
                IllegalStateException error = assertThrows(
                        IllegalStateException.class,
                        () -> cargador.run(new DefaultApplicationArguments(new String[0])));

                assertThat(error.getMessage())
                        .contains(
                                CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1,
                                CargadorDatosDesarrollo.ENV_ADMINISTRADOR_2)
                        .doesNotContain(secretoDuplicado);
                assertNoContieneSecretos(error.getMessage(), variables);
                verifyNoInteractions(fachada);
                fachadaEstatica.verifyNoInteractions();
            });
        }
    }

    @Test
    void conservaLiteralUnaContrasenaConReferenciaExistente() {
        String secreto = "sintetico-${java.version}-" + UUID.randomUUID();
        Map<String, Object> variables = propiedadesValidas();
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1, secreto);

        try (MockedStatic<Fachada> fachadaEstatica = mockStatic(Fachada.class)) {
            Fachada fachada = mock(Fachada.class);
            fachadaEstatica.when(Fachada::getInstancia).thenReturn(fachada);

            contextoConVariables(variables).run(contexto -> {
                assertFalse(secreto.equals(
                        contexto.getEnvironment().getProperty(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1)));

                contexto.getBean(CargadorDatosDesarrollo.class)
                        .run(new DefaultApplicationArguments(new String[0]));

                org.mockito.ArgumentCaptor<Administrador> captor =
                        org.mockito.ArgumentCaptor.forClass(Administrador.class);
                verify(fachada, times(2)).agregarAdministrador(captor.capture());
                assertTrue(captor.getAllValues().get(0).esPasswordCorrecto(secreto));
            });
        }
    }

    @Test
    void conservaPlaceholderInexistenteSinResolverloNiExponerlo() {
        String secreto = "sintetico-${propiedad.inexistente."
                + UUID.randomUUID() + "}";
        Map<String, Object> variables = propiedadesValidas();
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1, secreto);

        try (MockedStatic<Fachada> fachadaEstatica = mockStatic(Fachada.class)) {
            Fachada fachada = mock(Fachada.class);
            fachadaEstatica.when(Fachada::getInstancia).thenReturn(fachada);

            contextoConVariables(variables).run(contexto -> {
                Exception error = null;
                try {
                    contexto.getBean(CargadorDatosDesarrollo.class)
                            .run(new DefaultApplicationArguments(new String[0]));
                } catch (Exception excepcion) {
                    error = excepcion;
                }
                assertTrue(error == null, "No se deben resolver placeholders de contraseñas");

                org.mockito.ArgumentCaptor<Administrador> captor =
                        org.mockito.ArgumentCaptor.forClass(Administrador.class);
                verify(fachada, times(2)).agregarAdministrador(captor.capture());
                assertTrue(captor.getAllValues().get(0).esPasswordCorrecto(secreto));
            });
        }
    }

    private static ApplicationContextRunner contextoConVariables(Map<String, Object> variables) {
        return new ApplicationContextRunner()
                .withInitializer(context -> context.setEnvironment(new EntornoDesarrollo(variables)))
                .withUserConfiguration(CargadorDatosDesarrollo.class);
    }

    private static Map<String, Object> propiedadesValidas() {
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_1, secretoSintetico());
        variables.put(CargadorDatosDesarrollo.ENV_ADMINISTRADOR_2, secretoSintetico());
        variables.put(CargadorDatosDesarrollo.ENV_PROPIETARIO_1, secretoSintetico());
        variables.put(CargadorDatosDesarrollo.ENV_PROPIETARIO_2, secretoSintetico());
        variables.put(CargadorDatosDesarrollo.ENV_PROPIETARIO_DESHABILITADO, secretoSintetico());
        return variables;
    }

    private static void assertNoContieneSecretos(String mensaje, Map<String, Object> variables) {
        for (Object valor : variables.values()) {
            if (valor instanceof String secreto && !secreto.isEmpty()) {
                assertFalse(mensaje.contains(secreto));
            }
        }
    }

    private static String secretoSintetico() {
        return "prueba-" + UUID.randomUUID();
    }

    private static final class EntornoDesarrollo extends StandardEnvironment {
        private final Map<String, Object> variables;

        private EntornoDesarrollo(Map<String, Object> variables) {
            this.variables = Map.copyOf(variables);
            getPropertySources().addFirst(new MapPropertySource("variablesSinteticas", this.variables));
            setActiveProfiles("desarrollo");
        }

        @Override
        public Map<String, Object> getSystemEnvironment() {
            return variables == null ? super.getSystemEnvironment() : variables;
        }
    }
}
