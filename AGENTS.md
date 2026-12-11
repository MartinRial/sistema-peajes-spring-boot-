# Instrucciones para agentes de desarrollo

## Contexto y estado actual

Sistema de gestión de peajes, originalmente desarrollado como proyecto académico en la Universidad ORT Uruguay y en evolución hacia una aplicación profesional.

Estado verificado del proyecto:
- Java 21 y Spring Boot 3.5.6.
- Maven Wrapper funcional; en Windows, usar `.\mvnw.cmd`.
- Persistencia en memoria.
- Una prueba existente aprobada.
- La rama verificada es `feature/professional-evolution`.
- `.\mvnw.cmd clean verify` finalizó correctamente.

Este estado describe las capacidades actuales; no implica que las propuestas arquitectónicas siguientes ya estén implementadas.

## Dirección arquitectónica futura

Evolucionar de forma incremental hacia un monolito modular con arquitectura hexagonal pragmática.

- Aplicar SOLID, GRASP y Clean Code con criterio práctico.
- Preservar State y Strategy cuando aporten valor.
- Preferir inyección de dependencias por constructor y evitar dependencias circulares.
- Proteger las invariantes del dominio.
- No introducir microservicios ni abstracciones innecesarias.

## Calidad y seguridad

- Mantener la nomenclatura en español del código existente.
- Favorecer alta cohesión, bajo acoplamiento y cambios pequeños y focalizados.
- Usar `BigDecimal` en nuevas implementaciones monetarias.
- No alterar reglas de negocio sin autorización explícita.
- Evitar duplicación y exposición de estado mutable.
- No almacenar credenciales reales ni exponer información sensible; utilizar datos sintéticos.
- Validar entradas y permisos en el backend.

## Pruebas y verificaciones

- Crear pruebas de caracterización antes de refactorizar.
- Agregar pruebas para nuevas funcionalidades.
- Ejecutar las verificaciones relevantes mediante Maven Wrapper y comunicar sus resultados reales.
- No ocultar fallos ni afirmar verificaciones que no se hayan ejecutado.

## Flujo de trabajo

- Analizar el código y sus patrones antes de implementar.
- Informar los archivos modificados y las decisiones técnicas relevantes.
- Solicitar autorización antes de incorporar dependencias.
- No realizar commits, push ni despliegues sin autorización.
- Redactar mensajes de commit descriptivos en español.
- Redactar mensajes de commit descriptivos en español.
- No modificar archivos ajenos al alcance de la tarea.
- No considerar una tarea finalizada sin verificar sus criterios de aceptación.
