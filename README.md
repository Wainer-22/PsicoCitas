# PsicoCitas

Aplicación para la gestión de citas de una clínica psicológica. Permite a los pacientes reservar y administrar sus citas, a los psicólogos gestionar su agenda y disponibilidad, y a los administradores supervisar la operación.

## Roles de usuario

* Paciente: Registrarse, consultar disponibilidad, reservar, reprogramar y cancelar citas.
* Psicólogo: Ver sus citas y agenda, definir y bloquear horarios.
* Administrador: Gestionar usuarios, psicólogos, horarios, citas y permisos.



## Stack Tecnológico

|Capa|Tecnologías|
|:-:|-|
|**Backend**|Java, Spring Boot (Spring MVC, Spring Security)|
|**Frontend**|Thymeleaf, HTML5, CSS3, Bootstrap, JavaScript|
|**Persistencia**|Hibernate/JPA, MySQL|
|**Infraestructura**|Render.com (despliegue), Firebase Storage (archivos), Git y GitHub (control de versiones)|

## Colaboradores

* Gabriel Farian Araya López 
* Luis Carlos Campos Vega 
* Wainer Oreamuno Maroto 
* Sebastián Mena Sibaja





\## Configuracion del entorno de desarrollo



\### Requisitos



\- Java JDK 21

\- MySQL 8

\- Git

\- NetBeans

\- Maven Wrapper



\### Base de datos



Crear la base de datos en MySQL:



CREATE DATABASE IF NOT EXISTS psicocitas

CHARACTER SET utf8mb4

COLLATE utf8mb4\_unicode\_ci;



\### Variables de entorno (Windows CMD)



set "DB\_URL=jdbc:mysql://localhost:3306/psicocitas"

set "DB\_USER=root"

set "DB\_PASSWORD=TU\_CONTRASENA"



\### Ejecutar la aplicacion



mvnw.cmd clean compile



mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"



Abrir http://localhost:8080



\### Inicializacion automatica



El perfil demo genera:



\- 9 tablas.

\- 9 claves foraneas.

\- 4 especialidades.

\- 5 estados de citas.

\- 3 psicologos de prueba.

\- 21 horarios de atencion.



\### Usuarios de prueba



\- valentina@example.com

\- mateo@example.com

\- lucia@example.com



Contrasena de demostracion: CalmaDemo2026!



Utilizar estas cuentas exclusivamente en ambientes

locales de demostracion.



\### Desarrollo colaborativo



\- main: version estable.

\- develop: integracion de funcionalidades.

\- feature/gabriel: base de datos, horarios y agenda.

\- feature/luis-carlos: modulo de citas.

\- feature/wainer: seguridad e internacionalizacion.



El proyecto Maven principal se encuentra en la raiz

del repositorio.



La carpeta PsicoCitas-luis contiene codigo anterior

pendiente de integracion. No ejecutar ese proyecto

como aplicacion principal ni eliminarlo hasta recuperar

sus funcionalidades.



Los cambios deben integrarse mediante Pull Requests.



