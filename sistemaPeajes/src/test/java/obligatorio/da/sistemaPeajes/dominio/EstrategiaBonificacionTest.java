package obligatorio.da.sistemaPeajes.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EstrategiaBonificacionTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("estrategiasYMontos")
    void calculaElImporteFinalSegunLaEstrategia(
            String nombreEstrategia,
            EstrategiaBonificacion estrategia,
            double tarifaBase,
            double importeEsperado) {
        Puesto puesto = new Puesto("Puesto de prueba", "Direccion sintetica");

        double importeFinal = estrategia.calcularBonificacion(puesto, tarifaBase);

        assertEquals(importeEsperado, importeFinal, 1e-9);
    }

    private static Stream<Arguments> estrategiasYMontos() {
        return Stream.of(
                Arguments.of("Exonerado", new Exonerado(), 100.0, 0.0),
                Arguments.of("Frecuente", new Frecuente(), 100.0, 50.0),
                Arguments.of("Trabajador", new Trabajador(), 100.0, 20.0));
    }
}
