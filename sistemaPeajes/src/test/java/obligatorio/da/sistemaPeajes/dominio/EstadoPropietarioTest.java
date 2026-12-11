package obligatorio.da.sistemaPeajes.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EstadoPropietarioTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("estadosYCapacidades")
    void informaLasCapacidadesCorrespondientesAlEstado(
            String nombreEstado,
            EstadoPropietario estado,
            boolean puedeIngresar,
            boolean puedeTransitar,
            boolean puedeAsignarBonificacion,
            boolean aplicanBonificaciones,
            boolean puedeRecibirNotificaciones) {
        assertEquals(nombreEstado, estado.getNombre());
        assertEquals(puedeIngresar, estado.puedeIngresar());
        assertEquals(puedeTransitar, estado.puedeTransitar());
        assertEquals(puedeAsignarBonificacion, estado.puedeAsignarBonificacion());
        assertEquals(aplicanBonificaciones, estado.aplicanBonificaciones());
        assertEquals(puedeRecibirNotificaciones, estado.puedeRecibirNotificaciones());
    }

    private static Stream<Arguments> estadosYCapacidades() {
        return Stream.of(
                Arguments.of("Habilitado", new Habilitado(), true, true, true, true, true),
                Arguments.of("Suspendido", new Suspendido(), true, false, true, true, true),
                Arguments.of("Penalizado", new Penalizado(), true, true, true, false, false),
                Arguments.of("Deshabilitado", new Deshabilitado(), false, false, false, false, true));
    }
}
