# Sistema de Gestión de Peajes – Spring Boot

Aplicación web para la gestión de un sistema de peajes, desarrollada en **Java y Spring Boot**, con foco en diseño de software, reglas de negocio y arquitectura orientada a dominio.

---

## Descripción general

El sistema permite:
- Administrar el cobro de peajes a vehículos categorizados.
- Gestionar propietarios con distintos **estados de habilitación**.
- Asignar **estrategias de bonificación** por puesto.
- Registrar tránsitos con cálculo automático de descuentos.
- Notificar eventos relevantes en **tiempo real** mediante *Server-Sent Events (SSE)*.

Cuenta con interfaces diferenciadas para **administradores** y **propietarios**, orientadas a escenarios de uso reales del dominio del sistema de peajes.

---

## Tecnologías utilizadas

| Tecnología | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.6 |
| Maven | Wrapper incluido |
| Lombok | — |
| HTML / CSS / JavaScript (vanilla) | — |
| Server-Sent Events (SSE) | — |

> **Nota**: la aplicación no utiliza base de datos.  
> Toda la información se gestiona en memoria durante la ejecución. El perfil predeterminado no precarga cuentas ni datos; los datos sintéticos se cargan únicamente con el perfil `desarrollo`.

---

## Arquitectura y decisiones de diseño

El proyecto aplica de forma explícita **patrones de diseño clásicos** y **principios GRASP**, buscando bajo acoplamiento, alta cohesión y extensibilidad.

### Patrones de diseño aplicados

| Patrón | Aplicación |
|---|---|
| **Singleton** | `Fachada` actúa como punto único de acceso a los servicios del dominio. |
| **Facade** | Centraliza la interacción entre controladores y servicios del sistema. |
| **State** | `EstadoPropietario` modela el comportamiento variable del propietario según su estado. |
| **Strategy** | `EstrategiaBonificacion` permite definir reglas de descuento intercambiables. |
| **Observer** | Utilizado para notificaciones en tiempo real combinando Observer + SSE. |

### Principios GRASP destacados

- **Experto de la Información**:  
  Las entidades calculan y exponen su propia lógica de negocio.
- **Alta cohesión / bajo acoplamiento**:  
  Separación clara entre dominio, servicios y controladores.
- **Controlador**:  
  Los controladores REST delegan la lógica de negocio a la fachada y servicios.

---

## Diseño del dominio

### Diagrama de estados del Propietario (State)

El comportamiento del propietario se modela mediante el patrón **State**, permitiendo que las reglas de negocio varíen dinámicamente según su estado (habilitado, suspendido, penalizado o deshabilitado).

![Diagrama de estados del Propietario](docs/uml-state-propietario.png)

---

### Estrategias de bonificación (Strategy)

El cálculo de descuentos se implementa mediante el patrón **Strategy**, permitiendo definir reglas de bonificación intercambiables sin modificar la lógica principal del sistema.

![Diagrama de Strategy – Bonificaciones](docs/uml-strategy-bonificaciones.png)

---
## Estructura del proyecto

```text
src/
├── main/
│   ├── java/
│   │   ├── excepciones/        # Excepciones de dominio y manejo global
│   │   ├── observador/         # Infraestructura del patrón Observer
│   │   └── obligatorio/da/sistemaPeajes/
│   │       ├── controladores/  # Controladores REST (Spring MVC)
│   │       ├── configuracion/  # Configuración de datos de desarrollo
│   │       ├── dominio/        # Modelo de dominio
│   │       ├── dtos/           # Data Transfer Objects
│   │       ├── servicios/      # Lógica de negocio + Fachada
│   │       └── utils/          # Utilidades comunes
│   └── resources/
│       ├── application.properties
│       └── static/             # Frontend (HTML, CSS, JS)
```


---

## Modelo de dominio

### Entidades principales

- **Propietario** — Usuario con saldo, vehículos, bonificaciones, notificaciones y un estado que gobierna su comportamiento.
- **Administrador** — Usuario con acceso a funciones de gestión.
- **Vehículo** — Identificado por matrícula y categoría.
- **Puesto** — Punto de peaje con tarifas por categoría.
- **Tránsito** — Registro de paso por un puesto con cálculo de monto y bonificación.
- **Notificación** — Evento relevante generado por el sistema.

### Estados del propietario

| Estado | Puede ingresar | Puede transitar | Aplica bonificaciones | Recibe notificaciones |
|---|:---:|:---:|:---:|:---:|
| Habilitado | ✅ | ✅ | ✅ | ✅ |
| Suspendido | ✅ | ❌ | ✅ | ✅ |
| Penalizado | ✅ | ✅ | ❌ | ❌ |
| Deshabilitado | ❌ | ❌ | ❌ | ❌ |

---

## Funcionalidades por rol

### Administrador
- Login / Logout con sesión HTTP.
- Emulación de tránsitos con fecha y puesto configurable.
- Gestión de bonificaciones por propietario y puesto.
- Cambio de estado de propietarios.
- Recepción de eventos en tiempo real (SSE).

### Propietario
- Login / Logout con sesión HTTP.
- Tablero en tiempo real con:
  - Estado y saldo.
  - Bonificaciones asignadas.
  - Vehículos registrados.
  - Historial de tránsitos.
  - Notificaciones del sistema.

---

## Ejecución del proyecto

### Requisitos
- Java 21
- PowerShell
- Maven Wrapper incluido

### Perfil predeterminado

Desde la raíz del repositorio, ejecutar sin activar otro perfil. No se crean cuentas ni datos de demostración:

```powershell
Set-Location .\sistemaPeajes
.\mvnw.cmd spring-boot:run
```

### Perfil de desarrollo

El perfil `desarrollo` carga los datos sintéticos en memoria. Requiere cinco contraseñas distintas, una por cuenta. No hay contraseñas predeterminadas. El siguiente ejemplo las solicita sin mostrarlas en pantalla y las mantiene en el entorno del proceso durante la ejecución:

```powershell
Set-Location .\sistemaPeajes

function Set-SecretEnvironmentVariable([string]$name) {
    $secureValue = Read-Host -Prompt $name -AsSecureString
    $credential = [System.Net.NetworkCredential]::new('', $secureValue)
    [Environment]::SetEnvironmentVariable($name, $credential.Password, 'Process')
}

$secretNames = @(
    'SISTEMA_PEAJES_DEV_ADMIN_1_PASSWORD',
    'SISTEMA_PEAJES_DEV_ADMIN_2_PASSWORD',
    'SISTEMA_PEAJES_DEV_PROPIETARIO_1_PASSWORD',
    'SISTEMA_PEAJES_DEV_PROPIETARIO_2_PASSWORD',
    'SISTEMA_PEAJES_DEV_PROPIETARIO_DESHABILITADO_PASSWORD'
)

try {
    foreach ($name in $secretNames) {
        Set-SecretEnvironmentVariable $name
    }

    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=desarrollo"
}
finally {
    foreach ($name in $secretNames) {
        Remove-Item "Env:$name" -ErrorAction SilentlyContinue
    }
}
```

El cargador valida que todas las variables estén presentes y que sus valores no estén vacíos ni repetidos antes de modificar la fachada. Si falta alguna, el arranque falla con el nombre de la variable requerida, sin mostrar valores.

## Trabajo en equipo
Mi aporte principal se centró en:
- Diseño de la arquitectura del sistema.
- Modelado del dominio.
- Aplicación de patrones de diseño (State, Strategy, Facade).
- Implementación de reglas de negocio.
- Documentación técnica y diagramas UML.

El desarrollo se realizó de forma colaborativa, utilizando control de versiones con Git.
Este repositorio corresponde a una versión pública e individual del proyecto, utilizada con fines de presentación profesional y portfolio.

