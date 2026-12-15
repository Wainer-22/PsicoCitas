# 

# \# PsicoCitas — Calma

# 

# Aplicación web para la gestión de citas de una clínica psicológica.

# 

# El sistema permite a los pacientes reservar, consultar, cancelar y

# reprogramar citas, mientras que los psicólogos pueden administrar

# su agenda y disponibilidad.

# 

# El objetivo es facilitar la organización de las consultas psicológicas,

# evitar reservaciones duplicadas y mantener la trazabilidad de las

# operaciones realizadas.

# 

# \## Roles de usuario

# 

# \### Paciente

# 

# \- Registro e inicio de sesión.

# \- Consulta de profesionales disponibles.

# \- Consulta de horarios en tiempo real.

# \- Reservación de citas.

# \- Consulta de próximas citas.

# \- Historial personalizado.

# \- Cancelación de citas.

# \- Reprogramación de citas.

# 

# \### Psicólogo

# 

# \- Consulta de agenda personalizada.

# \- Visualización diaria, semanal y mensual.

# \- Consulta de pacientes y citas asignadas.

# \- Gestión de horarios de atención.

# \- Configuración de duración de sesiones.

# \- Identificación visual de los estados de las citas.

# \- Protección de citas existentes ante cambios de disponibilidad.

# 

# \### Administrador

# 

# \- Gestión de usuarios.

# \- Administración de profesionales.

# \- Supervisión general del sistema.

# \- Gestión de roles y permisos.

# 

# \## Stack tecnológico

# 

# | Capa | Tecnologías |

# |---|---|

# | Backend | Java 21, Spring Boot, Spring MVC |

# | Frontend | Thymeleaf, HTML5, CSS3, Bootstrap, JavaScript |

# | Persistencia | Hibernate, JPA, MySQL 8 |

# | Seguridad | Autenticación, sesiones, roles, PBKDF2 y tokens CSRF |

# | Control de versiones | Git y GitHub |

# | Desarrollo | NetBeans y Maven Wrapper |

# 

# \## Arquitectura

# 

# El proyecto utiliza una arquitectura organizada por capas:

# 

# \- Domain: entidades y modelos de datos.

# \- Repository: acceso a la base de datos.

# \- Service: reglas de negocio y operaciones transaccionales.

# \- Controller: procesamiento de solicitudes HTTP.

# \- Templates: interfaces desarrolladas con Thymeleaf.

# \- Static: recursos CSS y JavaScript.

# \- Database: scripts de instalación y actualización SQL.

# 

# \## Base de datos

# 

# El sistema dispone de 10 tablas y 11 claves foráneas.

# 

# \### Tablas

# 

# 1\. cita

# 2\. especialidad

# 3\. estado\_cita

# 4\. horario

# 5\. notificacion

# 6\. paciente

# 7\. psicologo

# 8\. transaccion\_cita

# 9\. usuario

# 10\. valoracion

# 

# \### Estados de las citas

# 

# \- PROGRAMADA

# \- CONFIRMADA

# \- REPROGRAMADA

# \- COMPLETADA

# \- CANCELADA

# 

# \### Auditoría transaccional

# 

# La tabla transaccion\_cita registra automáticamente las operaciones:

# 

# \- RESERVACION

# \- CANCELACION

# \- REPROGRAMACION

# 

# Cada registro almacena:

# 

# \- Identificador de la cita.

# \- Usuario responsable.

# \- Tipo de operación.

# \- Fecha y hora de ejecución.

# \- Fecha y hora anterior de la cita.

# \- Fecha y hora nueva de la cita.

# \- Estado anterior.

# \- Estado nuevo.

# 

# Las operaciones de citas y sus registros de auditoría se ejecutan

# dentro de una misma transacción.

# 

# Si ocurre un error durante el almacenamiento de la auditoría,

# la operación correspondiente se revierte mediante rollback.

# 

# La auditoría registra las operaciones exitosas realizadas después

# de la implementación de esta funcionalidad.

# 

# \## Seguridad e integridad

# 

# El módulo de gestión de citas incorpora:

# 

# \- Validación del usuario autenticado.

# \- Validación del rol del paciente.

# \- Protección contra modificación de citas ajenas.

# \- Protección CSRF en reservación, cancelación y reprogramación.

# \- Validación de fechas y horarios.

# \- Validación de profesionales activos.

# \- Validación de citas superpuestas.

# \- Bloqueos pesimistas mediante JPA.

# \- Prevención de reservaciones simultáneas del mismo horario.

# \- Transacciones con aislamiento READ\_COMMITTED.

# \- Almacenamiento de contraseñas mediante PBKDF2.

# 

# Las pruebas realizadas corresponden a un entorno local de desarrollo.

# 

# \## Configuración del entorno de desarrollo

# 

# \### Requisitos

# 

# \- Java JDK 21.

# \- MySQL 8.

# \- Git.

# \- NetBeans o un IDE compatible.

# \- Maven Wrapper incluido en el proyecto.

# 

# \### Clonar el repositorio

# 

# ```bash

# git clone https://github.com/Wainer-22/PsicoCitas.git

# cd PsicoCitas

# ```

# 

# \### Instalación de la base de datos desde cero

# 

# Abrir MySQL Workbench e importar el archivo:

# 

# ```text

# database/psicocitas.sql

# ```

# 

# El script contiene la estructura de la base de datos y los datos

# necesarios para realizar una demostración inicial.

# 

# La instalación limpia contiene:

# 

# \- 10 tablas.

# \- 11 claves foráneas.

# \- 4 especialidades.

# \- 5 estados de citas.

# \- 3 psicólogos de demostración.

# \- 21 horarios de atención.

# \- 0 pacientes registrados.

# \- 0 citas registradas.

# \- 0 transacciones registradas.

# 

# El respaldo no contiene los datos personales ni las citas

# generadas durante las pruebas locales de desarrollo.

# 

# \### Actualización de una base de datos existente

# 

# Si ya existe una instalación anterior de PsicoCitas, realizar

# un respaldo antes de aplicar modificaciones.

# 

# Para incorporar la tabla de auditoría, ejecutar:

# 

# ```text

# database/transaccion\_cita.sql

# ```

# 

# Este script crea la tabla de transacciones sin eliminar

# los registros existentes.

# 

# No importar el respaldo completo sobre una base de datos

# que ya contiene información.

# 

# \### Variables de entorno — Windows CMD

# 

# ```cmd

# set "DB\_URL=jdbc:mysql://localhost:3306/psicocitas"

# set "DB\_USER=root"

# set "DB\_PASSWORD=TU\_CONTRASENA"

# ```

# 

# Sustituir los valores por las credenciales correspondientes

# a la instalación local de MySQL.

# 

# No publicar contraseñas personales ni credenciales reales

# en el repositorio.

# 

# \### Compilar la aplicación

# 

# ```cmd

# mvnw.cmd clean compile

# ```

# 

# \### Ejecutar la aplicación

# 

# ```cmd

# mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"

# ```

# 

# Abrir en el navegador:

# 

# ```text

# http://localhost:8080

# ```

# 

# \### Perfil de demostración

# 

# El perfil demo inicializa los datos necesarios para las pruebas

# locales del sistema.

# 

# \## Usuarios de demostración

# 

# | Profesional | Correo |

# |---|---|

# | Valentina Ruiz | valentina@example.com |

# | Mateo Castillo | mateo@example.com |

# | Lucía Herrera | lucia@example.com |

# 

# Contraseña de demostración:

# 

# ```text

# CalmaDemo2026!

# ```

# 

# Estas cuentas deben utilizarse exclusivamente en ambientes

# locales de demostración.

# 

# Para probar las funcionalidades del paciente, registrar una

# cuenta desde la interfaz de la aplicación.

# 

# \## Rutas principales

# 

# | Ruta | Funcionalidad |

# |---|---|

# | /paciente/registro | Registro de pacientes |

# | /paciente/inicio | Inicio del paciente |

# | /paciente/reservar | Reservación de citas |

# | /paciente/citas | Próximas citas e historial |

# | /paciente/citas/reprogramar | Reprogramación de citas |

# | /psicologo/agenda | Agenda personalizada |

# | /psicologo/disponibilidad | Gestión de horarios |

# 

# Las rutas protegidas requieren una sesión y un rol autorizado.

# 

# \## Pruebas realizadas

# 

# Durante el desarrollo se realizaron pruebas funcionales

# y de integración en un entorno local.

# 

# \### Base de datos

# 

# \- Importación del respaldo en una base independiente.

# \- Verificación de las 10 tablas.

# \- Verificación de las 11 claves foráneas.

# \- Verificación de los datos de demostración.

# \- Inicio de Spring Boot utilizando una instalación limpia.

# 

# \### Gestión de citas

# 

# \- Reservación de citas.

# \- Consulta de disponibilidad.

# \- Historial personalizado por paciente.

# \- Cancelación de citas.

# \- Liberación de horarios cancelados.

# \- Reprogramación conservando el identificador original.

# \- Actualización de la agenda del psicólogo.

# \- Rechazo de horarios ocupados.

# 

# \### Seguridad

# 

# \- Restricción de acceso según el rol.

# \- Protección contra cancelación de citas ajenas.

# \- Protección contra reprogramación de citas ajenas.

# \- Rechazo de cancelaciones repetidas.

# \- Rechazo de tokens CSRF inválidos en cancelación

# &#x20; y reprogramación.

### Pruebas automatizadas de reserva

Con Java 21, ejecuta `mvn test -Dtest=ReservaCitaTests` desde la raíz.
Las pruebas usan MockMvc y H2 en memoria con los profesionales del perfil
`demo`. No requieren una instancia de MySQL.

- La confirmación exige el token del resumen de la misma sesión. Si falta,
  es incorrecto, pertenece a otra sesión o ya se usó, responde con HTTP 403.
- Un paciente no puede reservar ni reprogramar una cita que se cruce con
  otra activa, aunque los profesionales sean distintos. Se permiten citas
  contiguas y las canceladas dejan libre el intervalo.

# 

# \### Auditoría y transacciones

# 

# \- Registro automático de reservaciones.

# \- Registro automático de cancelaciones.

# \- Registro automático de reprogramaciones.

# \- Conservación de los valores anteriores y nuevos.

# \- Prueba de rollback mediante un fallo controlado

# &#x20; en la tabla de auditoría.

# 

# \### Concurrencia

# 

# Se ejecutó una prueba con dos pacientes que intentaron reservar

# el mismo horario del mismo profesional.

# 

# Resultado:

# 

# \- Dos solicitudes procesadas.

# \- Una reservación exitosa.

# \- Una solicitud rechazada por falta de disponibilidad.

# \- Una sola cita almacenada en MySQL.

# \- Cero reservaciones duplicadas para el horario probado.

# 

# \## Desarrollo colaborativo

# 

# El proyecto utiliza Git y GitHub para organizar el desarrollo,

# mantener el historial de cambios y facilitar la revisión de código.

# 

# \### Ramas

# 

# \- main: versión estable.

# \- develop: integración de funcionalidades.

# \- feature/gabriel: infraestructura y base de datos.

# \- feature/gabriel-horarios-agenda: disponibilidad y agenda.

# \- feature/gabriel-reservaciones: gestión de citas, auditoría

# &#x20; y seguridad transaccional.

# \- feature/wainer: seguridad general e internacionalización.

# 

# Los cambios deben integrarse mediante Pull Requests y revisión

# de código antes de incorporarse a la versión estable.

# 

# El proyecto Maven principal se encuentra en la raíz del repositorio.

# 

# La carpeta PsicoCitas-luis contiene código anterior y no debe

# ejecutarse como aplicación principal.

# 

# \## Equipo de desarrollo

# 

# \### Integrantes activos

# 

# \- Gabriel Farian Araya López.

# \- Wainer Oreamuno Maroto.

# 

# \### Colaboradores mencionados en la documentación inicial

# 

# \- Luis Carlos Campos Vega.

# \- Sebastián Mena Sibaja.

# 

# \## Distribución de responsabilidades

# 

# \### Gabriel Farian Araya López

# 

# \- Infraestructura y persistencia.

# \- Configuración de MySQL.

# \- Entidades y repositorios JPA.

# \- Datos de demostración.

# \- Disponibilidad de profesionales.

# \- Agenda personalizada.

# \- Gestión de horarios.

# \- Reservación de citas.

# \- Historial personalizado.

# \- Cancelación de citas.

# \- Reprogramación de citas.

# \- Auditoría transaccional.

# \- Validaciones de seguridad en la gestión de citas.

# \- Pruebas de rollback y concurrencia.

# \- Respaldo SQL y documentación técnica.

# 

# \### Wainer Oreamuno Maroto

# 

# \- Autenticación y autorización general.

# \- Administración de roles y permisos.

# \- Gestión de usuarios.

# \- Internacionalización.

# \- Integración y revisión de funcionalidades.

# 

# \## Consideraciones

# 

# PsicoCitas es un proyecto académico desarrollado con fines

# educativos y de demostración.

# 

# Antes de utilizar el sistema en un entorno de producción,

# se requiere una revisión integral de seguridad, privacidad,

# configuración, infraestructura y protección de datos.



