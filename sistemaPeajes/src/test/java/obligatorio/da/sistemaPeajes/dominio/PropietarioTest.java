package obligatorio.da.sistemaPeajes.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Date;
import java.util.stream.Stream;

import excepciones.PeajeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class PropietarioTest {

    @Test
    void iniciaHabilitado() {
        Propietario propietario = nuevoPropietario(100.0);

        assertEquals("Habilitado", propietario.getNombreEstado());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("estadosYCapacidades")
    void delegaLasCapacidadesAlEstadoVigente(
            String nombreEstado,
            EstadoPropietario estado,
            boolean puedeIngresar,
            boolean puedeTransitar,
            boolean puedeAsignarBonificacion,
            boolean aplicanBonificaciones,
            boolean puedeRecibirNotificaciones) throws PeajeException {
        Propietario propietario = nuevoPropietario(100.0);
        if (!"Habilitado".equals(nombreEstado)) {
            propietario.setEstado(estado);
        }

        assertEquals(puedeIngresar, propietario.puedeIngresar());
        assertEquals(puedeTransitar, propietario.puedeTransitar());
        assertEquals(puedeAsignarBonificacion, propietario.puedeAsignarBonificacion());
        assertEquals(aplicanBonificaciones, propietario.aplicanBonificaciones());
        assertEquals(puedeRecibirNotificaciones, propietario.puedeRecibirNotificaciones());
    }

    @Test
    void permiteTransicionesEntreEstados() throws PeajeException {
        Propietario propietario = nuevoPropietario(100.0);

        propietario.suspender();
        assertEquals("Suspendido", propietario.getNombreEstado());

        propietario.penalizar();
        assertEquals("Penalizado", propietario.getNombreEstado());

        propietario.deshabilitar();
        assertEquals("Deshabilitado", propietario.getNombreEstado());

        propietario.habilitar();
        assertEquals("Habilitado", propietario.getNombreEstado());
    }

    @Test
    void rechazaEstadoNulo() {
        Propietario propietario = nuevoPropietario(100.0);

        assertThrows(PeajeException.class, () -> propietario.setEstado(null));
        assertEquals("Habilitado", propietario.getNombreEstado());
    }

    @Test
    void rechazaAsignarElMismoEstado() {
        Propietario propietario = nuevoPropietario(100.0);

        assertThrows(PeajeException.class, () -> propietario.setEstado(new Habilitado()));
        assertEquals("Habilitado", propietario.getNombreEstado());
    }

    @Test
    void agregaSaldoCorrectamente() {
        Propietario propietario = nuevoPropietario(100.0);

        propietario.agregarSaldo(25.0);

        assertEquals(125.0, propietario.getSaldoActual(), 1e-9);
    }

    @Test
    void descuentaSaldoCorrectamente() {
        Propietario propietario = nuevoPropietario(100.0);

        propietario.descontarSaldo(25.0);

        assertEquals(75.0, propietario.getSaldoActual(), 1e-9);
    }

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, -5.0 })
    void rechazaImportesNoPositivosAlAgregarSaldo(double monto) {
        Propietario propietario = nuevoPropietario(100.0);

        assertThrows(IllegalArgumentException.class, () -> propietario.agregarSaldo(monto));
        assertEquals(100.0, propietario.getSaldoActual(), 1e-9);
    }

    @ParameterizedTest
    @ValueSource(doubles = { 0.0, -5.0 })
    void rechazaImportesNoPositivosAlDescontarSaldo(double monto) {
        Propietario propietario = nuevoPropietario(100.0);

        assertThrows(IllegalArgumentException.class, () -> propietario.descontarSaldo(monto));
        assertEquals(100.0, propietario.getSaldoActual(), 1e-9);
    }

    @Test
    void rechazaDescontarMasSaldoDelDisponibleSinModificarlo() {
        Propietario propietario = nuevoPropietario(50.0);

        assertThrows(IllegalStateException.class, () -> propietario.descontarSaldo(50.01));

        assertEquals(50.0, propietario.getSaldoActual(), 1e-9);
    }

    @Test
    void procesaPagoSinBonificacion() throws PeajeException {
        Propietario propietario = nuevoPropietario(100.0);
        Puesto puesto = nuevoPuesto();

        double importePagado = propietario.procesarPagoTransito(puesto, 25.0);

        assertEquals(25.0, importePagado, 1e-9);
        assertEquals(75.0, propietario.getSaldoActual(), 1e-9);
    }

    @Test
    void procesaPagoConExoneracionSinDescontarSaldo() throws PeajeException {
        Propietario propietario = nuevoPropietario(100.0);
        Puesto puesto = nuevoPuesto();
        propietario.agregarBonificacion(new AsignacionBonificacion(new Exonerado(), puesto, new Date(0L)));

        double importePagado = propietario.procesarPagoTransito(puesto, 25.0);

        assertEquals(0.0, importePagado, 1e-9);
        assertEquals(100.0, propietario.getSaldoActual(), 1e-9);
    }

    @Test
    void propietarioPenalizadoPagaLaTarifaCompleta() throws PeajeException {
        Propietario propietario = nuevoPropietario(100.0);
        Puesto puesto = nuevoPuesto();
        propietario.agregarBonificacion(new AsignacionBonificacion(new Exonerado(), puesto, new Date(0L)));
        propietario.penalizar();

        double importePagado = propietario.procesarPagoTransito(puesto, 25.0);

        assertEquals(25.0, importePagado, 1e-9);
        assertEquals(75.0, propietario.getSaldoActual(), 1e-9);
    }

    @Test
    void rechazaPagoConSaldoInsuficienteSinModificarlo() {
        Propietario propietario = nuevoPropietario(10.0);

        assertThrows(PeajeException.class, () -> propietario.procesarPagoTransito(nuevoPuesto(), 25.0));

        assertEquals(10.0, propietario.getSaldoActual(), 1e-9);
    }

    private static Stream<Arguments> estadosYCapacidades() {
        return Stream.of(
                Arguments.of("Habilitado", new Habilitado(), true, true, true, true, true),
                Arguments.of("Suspendido", new Suspendido(), true, false, true, true, true),
                Arguments.of("Penalizado", new Penalizado(), true, true, true, false, false),
                Arguments.of("Deshabilitado", new Deshabilitado(), false, false, false, false, true));
    }

    private Propietario nuevoPropietario(double saldo) {
        return new Propietario("12345678", "clave-sintetica", "Propietario de prueba", saldo, 10.0);
    }

    private Puesto nuevoPuesto() {
        return new Puesto("Puesto de prueba", "Direccion sintetica");
    }
}
