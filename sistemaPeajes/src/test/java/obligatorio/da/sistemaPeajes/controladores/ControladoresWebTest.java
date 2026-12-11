package obligatorio.da.sistemaPeajes.controladores;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import excepciones.PeajeException;
import obligatorio.da.sistemaPeajes.dominio.Administrador;
import obligatorio.da.sistemaPeajes.dominio.Categoria;
import obligatorio.da.sistemaPeajes.dominio.EstadoPropietario;
import obligatorio.da.sistemaPeajes.dominio.Puesto;
import obligatorio.da.sistemaPeajes.dominio.Propietario;
import obligatorio.da.sistemaPeajes.dominio.Tarifa;
import obligatorio.da.sistemaPeajes.dominio.Vehiculo;
import obligatorio.da.sistemaPeajes.servicios.Fachada;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Execution(ExecutionMode.SAME_THREAD)
class ControladoresWebTest {

    private static final String LOGIN_ADMIN = "/usuarios/admins/acceso/login";
    private static final String LOGOUT_ADMIN = "/usuarios/admins/acceso/logout";
    private static final String LOGIN_PROPIETARIO = "/usuarios/propietarios/acceso/login";
    private static final String LOGOUT_PROPIETARIO = "/usuarios/propietarios/acceso/logout";
    private static final String VISTA_MENU_ADMIN = "/usuarios/admins/menu/vistaConectada";
    private static final String VISTA_TRANSITO = "/usuarios/admins/emular-transito/vistaConectada";
    private static final String TARIFAS = "/usuarios/admins/emular-transito/tarifas";
    private static final String REGISTRAR_TRANSITO = "/usuarios/admins/emular-transito/registrar";
    private static final String VISTA_ESTADOS = "/usuarios/admins/estado-propietario/vistaConectada";
    private static final String CAMBIAR_ESTADO = "/usuarios/admins/estado-propietario/cambiarEstado";
    private static final String VISTA_BONIFICACIONES = "/usuarios/admins/bonificaciones/vistaConectada";
    private static final String ASIGNAR_BONIFICACION = "/usuarios/admins/bonificaciones/asignarBonificacion";
    private static final String VISTA_TABLERO_PROPIETARIO = "/usuarios/propietarios/tablero/vistaConectada";
    private static final String CERRAR_TABLERO_PROPIETARIO = "/usuarios/propietarios/tablero/vistaCerrada";
    private static final String BORRAR_NOTIFICACIONES = "/usuarios/propietarios/tablero/borrarNotificaciones";
    private static final AtomicLong SECUENCIA_DATOS = new AtomicLong(90_000_000L);

    private static CredencialesAdministrador administradorSintetico;

    @Autowired
    private MockMvc mockMvc;

    private final Fachada fachada = Fachada.getInstancia();
    private final List<Propietario> propietariosCreados = new ArrayList<>();
    private final List<Puesto> puestosCreados = new ArrayList<>();
    private final List<MockHttpSession> sesionesAdministrativas = new ArrayList<>();
    private final List<MockHttpSession> sesionesPropietario = new ArrayList<>();

    @BeforeAll
    static void registrarAdministradorSintetico() throws PeajeException {
        String cedula = nuevoIdentificador();
        administradorSintetico = new CredencialesAdministrador(
                new Administrador(cedula, "clave-admin-" + cedula, "Administrador de prueba"),
                "clave-admin-" + cedula);
        Fachada.getInstancia().agregarAdministrador(administradorSintetico.usuario());
    }

    @AfterEach
    void cerrarSesionesYLimpiarDatos() throws Exception {
        for (MockHttpSession sesion : new ArrayList<>(sesionesPropietario)) {
            mockMvc.perform(post(CERRAR_TABLERO_PROPIETARIO).session(sesion))
                    .andExpect(status().isOk());
            mockMvc.perform(post(LOGOUT_PROPIETARIO).session(sesion))
                    .andExpect(status().isOk());
        }
        sesionesPropietario.clear();

        for (MockHttpSession sesion : new ArrayList<>(sesionesAdministrativas)) {
            mockMvc.perform(post(LOGOUT_ADMIN).session(sesion))
                    .andExpect(status().isOk());
        }
        sesionesAdministrativas.clear();

        fachada.getPropietarios().removeAll(propietariosCreados);
        fachada.getPuestos().removeAll(puestosCreados);
        propietariosCreados.clear();
        puestosCreados.clear();
    }

    @Test
    void iniciaSesionAdministradorYDevuelveDestinoDelMenu() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();

        assertNotNull(sesion);
    }

    @Test
    void iniciaSesionPropietarioYDevuelveDestinoDelTablero() throws Exception {
        CredencialesPropietario credenciales = registrarPropietario(800.0, false, false);

        MockHttpSession sesion = iniciarSesionPropietario(credenciales);

        assertNotNull(sesion);
    }

    @Test
    void rechazaCredencialesIncorrectas() throws Exception {
        CredencialesPropietario credenciales = registrarPropietario(800.0, false, false);

        mockMvc.perform(post(LOGIN_PROPIETARIO)
                        .param("cedula", credenciales.usuario().getCedula())
                        .param("contrasena", "clave-incorrecta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("error"))
                .andExpect(jsonPath("$[0].parametro").value("Acceso denegado"));
    }

    @Test
    void rechazaElIngresoDelPropietarioDeshabilitado() throws Exception {
        CredencialesPropietario credenciales = registrarPropietario(800.0, true, false);

        mockMvc.perform(post(LOGIN_PROPIETARIO)
                        .param("cedula", credenciales.usuario().getCedula())
                        .param("contrasena", credenciales.contrasena()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("error"))
                .andExpect(jsonPath("$[0].parametro")
                        .value("Usuario deshabilitado, no puede ingresar al sistema"));
    }

    @Test
    void cierraSesionDelAdministrador() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();
        sesionesAdministrativas.remove(sesion);

        mockMvc.perform(post(LOGOUT_ADMIN).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("logoutExitoso"))
                .andExpect(jsonPath("$[0].parametro").value("login.html"));
    }

    @Test
    void cargaMenuAdministrativoParaAdministradorAutenticado() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();

        mockMvc.perform(get(VISTA_MENU_ADMIN).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("nombreCompleto"))
                .andExpect(jsonPath("$[0].parametro").value("Administrador de prueba"));
    }

    @Test
    void consultaTarifasDelPuestoSeleccionado() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();
        Puesto puesto = registrarPuestoConTarifa();
        String categoria = puesto.getTarifas().get(0).getCategoria().getNombre();

        mockMvc.perform(get(VISTA_TRANSITO).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("puestos"))
                .andExpect(jsonPath("$[0].parametro[*].nombre", hasItem(puesto.getNombre())));

        int posicionPuesto = fachada.getPuestos().indexOf(puesto);
        mockMvc.perform(post(TARIFAS)
                        .session(sesion)
                        .param("posPuesto", Integer.toString(posicionPuesto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("tarifas"))
                .andExpect(jsonPath("$[0].parametro[0]['categoría']").value(categoria))
                .andExpect(jsonPath("$[0].parametro[0].monto").value("$ 125,50"));
    }

    @Test
    void registraTransitoValidoYDevuelveSusDatos() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();
        CredencialesPropietario credenciales = registrarPropietario(1_000.0, false, false);
        Puesto puesto = registrarPuestoConTarifa();
        String matricula = "TEST" + nuevoIdentificador();
        Vehiculo vehiculo = new Vehiculo(
                matricula,
                "Modelo sintetico",
                "Azul",
                puesto.getTarifas().get(0).getCategoria());
        fachada.agregarVehiculo(vehiculo, credenciales.usuario());

        mockMvc.perform(get(VISTA_TRANSITO).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].parametro[*].nombre", hasItem(puesto.getNombre())));

        int posicionPuesto = fachada.getPuestos().indexOf(puesto);
        mockMvc.perform(post(REGISTRAR_TRANSITO)
                        .session(sesion)
                        .param("posPuesto", Integer.toString(posicionPuesto))
                        .param("matricula", matricula)
                        .param("fecha", "2026-03-15T10:30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("exito"))
                .andExpect(jsonPath("$[1].id").value("transito"))
                .andExpect(jsonPath("$[1].parametro.matricula").value(matricula))
                .andExpect(jsonPath("$[1].parametro.montoPagado").value(125.5));
    }

    @Test
    void cambiaElEstadoDelPropietarioYDevuelveLosDatosActualizados() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();
        CredencialesPropietario credenciales = registrarPropietario(800.0, false, false);
        int posicionSuspendido = posicionEstado("Suspendido");

        mockMvc.perform(get(VISTA_ESTADOS).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("estados"))
                .andExpect(jsonPath("$[0].parametro[" + posicionSuspendido + "].nombre")
                        .value("Suspendido"));

        mockMvc.perform(post(CAMBIAR_ESTADO)
                        .session(sesion)
                        .param("cedula", credenciales.usuario().getCedula())
                        .param("posEstado", Integer.toString(posicionSuspendido)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("exito"))
                .andExpect(jsonPath("$[1].id").value("propietario"))
                .andExpect(jsonPath("$[1].parametro.estado").value("Suspendido"));
    }

    @Test
    void asignaBonificacionAlPropietarioYDevuelveLaAsignacion() throws Exception {
        MockHttpSession sesion = iniciarSesionAdministrador();
        CredencialesPropietario credenciales = registrarPropietario(800.0, false, false);
        Puesto puesto = registrarPuestoConTarifa();
        int posicionExonerado = fachada.getBonificaciones().stream()
                .map(bonificacion -> bonificacion.getNombre())
                .toList()
                .indexOf("Exonerado");

        mockMvc.perform(get(VISTA_BONIFICACIONES).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("bonificaciones"))
                .andExpect(jsonPath("$[0].parametro[" + posicionExonerado + "].nombre")
                        .value("Exonerado"))
                .andExpect(jsonPath("$[1].id").value("puestos"))
                .andExpect(jsonPath("$[1].parametro[*].nombre", hasItem(puesto.getNombre())));

        int posicionPuesto = fachada.getPuestos().indexOf(puesto);
        mockMvc.perform(post(ASIGNAR_BONIFICACION)
                        .session(sesion)
                        .param("cedula", credenciales.usuario().getCedula())
                        .param("posBonificacion", Integer.toString(posicionExonerado))
                        .param("posPuesto", Integer.toString(posicionPuesto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("exito"))
                .andExpect(jsonPath("$[1].id").value("propietario"))
                .andExpect(jsonPath("$[1].parametro.bonificaciones", hasSize(1)))
                .andExpect(jsonPath("$[1].parametro.bonificaciones[0].nombreBonificacion")
                        .value("Exonerado"))
                .andExpect(jsonPath("$[1].parametro.bonificaciones[0].nombrePuesto")
                        .value(puesto.getNombre()));
    }

    @Test
    void cargaTableroDelPropietarioAutenticadoConDatosYSaldo() throws Exception {
        CredencialesPropietario credenciales = registrarPropietario(1_234.5, false, false);
        MockHttpSession sesion = iniciarSesionPropietario(credenciales);

        mockMvc.perform(get(VISTA_TABLERO_PROPIETARIO).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].id").value("datosPropietario"))
                .andExpect(jsonPath("$[0].parametro.nombreCompleto")
                        .value(credenciales.usuario().getNombreCompleto()))
                .andExpect(jsonPath("$[0].parametro.estado").value("Habilitado"))
                .andExpect(jsonPath("$[0].parametro.saldoActual").value(1_234.5))
                .andExpect(jsonPath("$[1].id").value("bonificacionesAsignadas"))
                .andExpect(jsonPath("$[2].id").value("vehiculosRegistrados"))
                .andExpect(jsonPath("$[3].id").value("transitosRealizados"))
                .andExpect(jsonPath("$[4].id").value("notificaciones"));
    }

    @Test
    void borraLasNotificacionesDelPropietarioAutenticado() throws Exception {
        CredencialesPropietario credenciales = registrarPropietario(800.0, false, true);
        MockHttpSession sesion = iniciarSesionPropietario(credenciales);

        mockMvc.perform(post(BORRAR_NOTIFICACIONES).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("exito"))
                .andExpect(jsonPath("$[1].id").value("notificaciones"))
                .andExpect(jsonPath("$[1].parametro", hasSize(0)));

        mockMvc.perform(get(VISTA_TABLERO_PROPIETARIO).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[4].id").value("notificaciones"))
                .andExpect(jsonPath("$[4].parametro", hasSize(0)));
    }

    private MockHttpSession iniciarSesionAdministrador() throws Exception {
        MvcResult resultado = mockMvc.perform(post(LOGIN_ADMIN)
                        .param("cedula", administradorSintetico.usuario().getCedula())
                        .param("contrasena", administradorSintetico.contrasena()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("loginExitoso"))
                .andExpect(jsonPath("$[0].parametro").value("menu.html"))
                .andReturn();
        MockHttpSession sesion = (MockHttpSession) resultado.getRequest().getSession(false);
        assertNotNull(sesion);
        sesionesAdministrativas.add(sesion);
        return sesion;
    }

    private MockHttpSession iniciarSesionPropietario(CredencialesPropietario credenciales)
            throws Exception {
        MvcResult resultado = mockMvc.perform(post(LOGIN_PROPIETARIO)
                        .param("cedula", credenciales.usuario().getCedula())
                        .param("contrasena", credenciales.contrasena()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("loginExitoso"))
                .andExpect(jsonPath("$[0].parametro").value("panel.html"))
                .andReturn();
        MockHttpSession sesion = (MockHttpSession) resultado.getRequest().getSession(false);
        assertNotNull(sesion);
        sesionesPropietario.add(sesion);
        return sesion;
    }

    private CredencialesPropietario registrarPropietario(
            double saldo,
            boolean deshabilitado,
            boolean conNotificacion) throws PeajeException {
        String cedula = nuevoIdentificador();
        String contrasena = "clave-propietario-" + cedula;
        Propietario propietario = new Propietario(
                cedula,
                contrasena,
                "Propietario de prueba " + cedula,
                saldo,
                100.0);
        if (deshabilitado) {
            propietario.deshabilitar();
        } else if (conNotificacion) {
            propietario.suspender();
        }
        fachada.agregarPropietario(propietario);
        propietariosCreados.add(propietario);
        return new CredencialesPropietario(propietario, contrasena);
    }

    private Puesto registrarPuestoConTarifa() {
        String identificador = nuevoIdentificador();
        Categoria categoria = new Categoria("Categoria-" + identificador);
        Puesto puesto = new Puesto(
                "Puesto de prueba " + identificador,
                "Direccion sintetica " + identificador);
        puesto.getTarifas().add(new Tarifa(125.5, categoria));
        fachada.agregarPuesto(puesto);
        puestosCreados.add(puesto);
        return puesto;
    }

    private int posicionEstado(String nombreEstado) {
        List<EstadoPropietario> estados = fachada.getEstadosDisponibles();
        for (int indice = 0; indice < estados.size(); indice++) {
            if (nombreEstado.equals(estados.get(indice).getNombre())) {
                return indice;
            }
        }
        throw new AssertionError("No se encontró el estado " + nombreEstado);
    }

    private static String nuevoIdentificador() {
        return Long.toString(SECUENCIA_DATOS.incrementAndGet());
    }

    private record CredencialesAdministrador(Administrador usuario, String contrasena) {
    }

    private record CredencialesPropietario(Propietario usuario, String contrasena) {
    }
}
