# PsicoCitas

PsicoCitas es una aplicación web para gestionar las citas de una clínica de psicología. Los pacientes pueden reservar una consulta, los profesionales organizan su agenda y el personal administrativo gestiona las cuentas y los reportes.

[Instalación](#1-instalación) · [Configuración](#2-configuración) · [Ejecución](#3-ejecución) · [Usuarios de prueba](#4-usuarios-de-prueba) · [Módulos](#5-descripción-de-los-módulos)

## 1. Instalación

Para utilizar PsicoCitas se necesitan los siguientes programas.

| Programa | Uso |
|---|---|
| JDK 21 | Permite compilar y ejecutar la aplicación. |
| Apache NetBeans | Permite abrir, configurar y ejecutar el proyecto con Maven integrado. |
| MySQL Server | Almacena los usuarios, los horarios y las citas. |
| MySQL Workbench | Permite crear y consultar la base de datos. |
| Navegador web | Permite acceder a PsicoCitas. |

El proyecto se puede descargar desde [GitHub](https://github.com/Wainer-22/PsicoCitas) mediante **Code → Download ZIP**. Una vez extraído el archivo, se localiza la carpeta que contiene [pom.xml](pom.xml) y `src`.

## 2. Configuración

### Abrir el proyecto en NetBeans

1. En **File → Open Project** se selecciona la carpeta que contiene `pom.xml` y se pulsa **Open Project**.
2. En el panel **Projects** se hace clic derecho sobre **PsicoCitas** y se abre **Properties → Build → Compile**. En **Java Platform** se selecciona JDK 21. Si no aparece en la lista, se agrega desde **Tools → Java Platforms → Add Platform**.
3. Se guardan los cambios con **OK**. La primera descarga de dependencias requiere conexión a Internet.

### Crear la base de datos

1. En MySQL Workbench se abre la conexión al servidor local con un usuario que pueda crear bases de datos y tablas.
2. Se ejecuta `SHOW DATABASES LIKE 'psicocitas';` para comprobar si la base ya existe.
3. Si la consulta no devuelve resultados, se abre [psicocitas.sql](src/main/resources/psicocitas.sql) desde **File → Open SQL Script** y se ejecuta el archivo completo una sola vez.
4. Se actualiza la lista de esquemas y se comprueban las cuentas iniciales con la siguiente consulta.

```sql
USE psicocitas;
SELECT rol, COUNT(*) AS cantidad
FROM usuario
GROUP BY rol;
```

En una instalación nueva aparecen un administrador y tres psicólogos. También se cargan las especialidades, los horarios y los estados de las citas. Al inicio no hay pacientes ni citas.

**Si la base ya existe**, se recomienda hacer una copia de seguridad y revisar que las tablas coincidan con el archivo SQL. Volver a ejecutar el archivo completo puede causar errores o duplicar datos.

### Conectar PsicoCitas con MySQL

En la pestaña **Files** de NetBeans se abre [src/main/resources/application.properties](src/main/resources/application.properties). Se localizan las tres líneas que comienzan con `spring.datasource` y se ajustan los valores de conexión.

Por ejemplo, si MySQL se ejecuta en el equipo local y utiliza el puerto `3306`, las tres líneas pueden quedar así.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/psicocitas
spring.datasource.username=root
spring.datasource.password=clave_de_ejemplo
```

- Se comprueba que el servidor y el puerto coincidan con los de la conexión de Workbench.
- Se sustituyen `root` y `clave_de_ejemplo` por el usuario y la contraseña de MySQL. Si la cuenta no tiene contraseña, la última línea queda como `spring.datasource.password=`.
- Se conservan las demás propiedades y se guarda el archivo con **Ctrl + S**.

Las cuentas del apartado 4 se utilizan únicamente en el navegador.

**Antes de compartir el proyecto**, se restauran las tres líneas originales para evitar que se incluya la contraseña de MySQL. Si se va a compartir una copia compilada, se repite **Clean and Build** después de restaurarlas.

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/psicocitas}
spring.datasource.username=${DB_USER:root}
spring.datasource.password=${DB_PASSWORD:}
```

## 3. Ejecución

1. Con MySQL en funcionamiento, se hace clic derecho sobre **PsicoCitas** en el panel **Projects** y se selecciona **Clean and Build**.
2. Cuando aparece `BUILD SUCCESS` en la ventana **Output**, se hace clic derecho sobre el proyecto y se selecciona **Run Project**.
3. Si NetBeans solicita la clase principal, se selecciona `com.psicocitas.PsicocitasApplication`.
4. Cuando aparece `Started PsicocitasApplication` en **Output**, se abre [Iniciar sesión](http://127.0.0.1:8080/acceso/login) en el navegador.

La aplicación debe permanecer en ejecución mientras se utiliza el sistema. Para detenerla se pulsa el botón rojo de la ventana **Output**. En los siguientes inicios basta con comprobar que MySQL esté activo y seleccionar **Run Project**.

### Problemas frecuentes

| Problema | Solución |
|---|---|
| MySQL rechaza el acceso | Se comprueban el usuario y la contraseña en Workbench y se corrigen en `application.properties`. |
| No se encuentra la base de datos | Se verifica que el esquema `psicocitas` aparezca en Workbench y que la dirección y el puerto coincidan con `spring.datasource.url`. |
| El puerto 8080 está ocupado | Se cambia `server.port=8080` por `server.port=8081` en `application.properties`, se guarda el archivo y se vuelve a ejecutar el proyecto. El acceso queda en [el puerto 8081](http://127.0.0.1:8081/acceso/login). |

## 4. Usuarios de prueba

El archivo SQL crea las siguientes cuentas ficticias para iniciar sesión en el navegador.

| Perfil | Correo electrónico | Contraseña |
|---|---|---|
| Administrador | `admin.local@example.org` | `DemoAdmin2026` |
| Psicóloga Valentina Ruiz | `valentina@example.com` | `CalmaDemo2026!` |
| Psicólogo Mateo Castillo | `mateo@example.com` | `CalmaDemo2026!` |
| Psicóloga Lucía Herrera | `lucia@example.com` | `CalmaDemo2026!` |

### Registro de un paciente

La cuenta de paciente se crea desde [Crear cuenta](http://127.0.0.1:8080/paciente/registro). Para una demostración se pueden utilizar estos datos ficticios.

| Campo | Valor |
|---|---|
| Nombre y apellidos | Mario Mora |
| Teléfono | `88888888` |
| Correo electrónico | `mario@example.org` |
| Contraseña y confirmación | `DemoMario2026` |

Una vez confirmado el registro, se inicia sesión con el correo y la contraseña del paciente. Para cambiar de perfil se cierra la sesión actual.

## 5. Descripción de los módulos

### Acceso y registro

Permite crear cuentas de pacientes, iniciar sesión y cerrarla. Al ingresar, el sistema muestra el menú correspondiente al perfil de la cuenta. El idioma se puede cambiar entre español e inglés y se conserva durante la sesión.

### Paciente

- **Inicio y psicólogos.** Se consultan las próximas citas y los perfiles de los profesionales.
- **Reservar.** Se eligen el profesional, la fecha, la hora disponible y la modalidad. Antes de confirmar, el sistema vuelve a comprobar la disponibilidad.
- **Mis citas e historial.** Se pueden consultar, reprogramar o cancelar reservas y revisar citas anteriores.
- **Perfil y recordatorios.** Se actualizan los datos personales y se eligen los canales de aviso.

### Psicólogo

- **Inicio y agenda.** Se consultan las citas del día, la semana o el mes.
- **Estados y notas clínicas.** Se registra el resultado de la consulta y se agregan las notas correspondientes.
- **Disponibilidad y bloqueos.** Se definen los horarios de atención y los periodos en los que no se aceptan reservas.

### Administración

- **Inicio.** Se consultan los indicadores de actividad de la clínica.
- **Usuarios y cuentas.** Se registran y actualizan usuarios y se habilita o deshabilita su acceso.
- **Especialidades.** Se administran las especialidades y se asignan a los profesionales.
- **Reportes.** Se filtran las citas por fecha y profesional. Los resultados se pueden exportar a CSV o guardar como PDF desde la opción de impresión.

### Ejemplo de una reserva

1. Con la cuenta de Mario se selecciona **Reservar**, se elige a Valentina Ruiz y se confirma una hora disponible en una fecha futura. La reserva aparece en **Mis citas**.
2. Con la cuenta de Valentina se abre **Mi agenda** y se selecciona la misma fecha. Allí aparecen el paciente y la hora reservada.
3. Con la cuenta de administrador se abre **Reportes** y se filtra por la fecha y la profesional para consultar la misma cita.

Los horarios corresponden a Costa Rica. Los avisos por correo y SMS son simulados. El sistema registra el aviso 24 horas antes de la cita o en la siguiente revisión si falta menos tiempo. En caso de fallo, el reintento es manual.
