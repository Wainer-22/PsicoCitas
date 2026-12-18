
package com.psicocitas.service;

import com.psicocitas.domain.usuario;
import com.psicocitas.repository.usuarioRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class usuarioService {

    private final Mensajes textos;

    private final usuarioRepository usuarioRepository;
    private final pacienteRepository pacienteRepository;
    private final psicologoRepository psicologoRepository;

    @Transactional(readOnly = true)
    public List<usuario> getUsuarios() {
        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public usuario getUsuario(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        textos.get("mensaje.laCuentaSeleccionadaNoExiste")));
    }

    @Transactional
    public void guardar(usuario cuenta, String contrasenaNueva) {

        cuenta.setCorreo(cuenta.getCorreo().trim().toLowerCase());
        cuenta.setRol(cuenta.getRol().toUpperCase());

        if (!List.of("PACIENTE", "PSICOLOGO", "ADMINISTRADOR")
                .contains(cuenta.getRol())) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.seleccioneUnRolValido"));
        }

        boolean correoDuplicado = cuenta.getIdUsuario() == null
                ? usuarioRepository.existsByCorreoIgnoreCase(
                        cuenta.getCorreo())
                : usuarioRepository.existsByCorreoIgnoreCaseAndIdUsuarioNot(
                        cuenta.getCorreo(),
                        cuenta.getIdUsuario());

        if (correoDuplicado) {
            throw new IllegalArgumentException(
                    textos.get("mensaje.elCorreoYaSeEncuentraRegistradoDetalle"));
        }

        if (contrasenaNueva != null && !contrasenaNueva.isBlank()) {

            if (contrasenaNueva.length() < 8) {
                throw new IllegalArgumentException(
                        textos.get("mensaje.laContrasenaDebeTenerAlMenos"));
            }

            cuenta.setContrasena(hashContrasena(contrasenaNueva));

        } else if (cuenta.getIdUsuario() == null) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.laContrasenaEsObligatoriaParaUna"));
        }

        usuarioRepository.save(cuenta);
    }

    @Transactional
    public void registrarPaciente(
            String nombre,
            String apellidos,
            String correo,
            String telefono,
            String contrasena) {

        String normalizado = correo.trim().toLowerCase();

        if (usuarioRepository.existsByCorreoIgnoreCase(normalizado)) {
            throw new IllegalArgumentException(
                    textos.get("mensaje.elCorreoYaSeEncuentraRegistradoDetalle"));
        }

        // Crear la cuenta de usuario.
        usuario cuenta = new usuario();

        cuenta.setNombre(nombre.trim());
        cuenta.setApellidos(apellidos.trim());
        cuenta.setCorreo(normalizado);
        cuenta.setRol("PACIENTE");
        cuenta.setActivo(true);

        // Guardar usuario y proteger su contraseña.
        guardar(cuenta, contrasena);

        // Crear el perfil del paciente.
        com.psicocitas.domain.paciente paciente =
                new com.psicocitas.domain.paciente();

        paciente.setNombre(nombre.trim());
        paciente.setApellidos(apellidos.trim());
        paciente.setCorreo(normalizado);
        paciente.setTelefono(telefono.trim());
        paciente.setActivo(true);

        // Vincular el paciente con su cuenta de usuario.
        paciente.setUsuario(cuenta);

        // Guardar el paciente con su usuario vinculado.
        pacienteRepository.save(paciente);
    }

    @Transactional(readOnly = true)
    public usuario autenticar(String correo, String contrasena) {

        if (correo == null || correo.isBlank() || contrasena == null || contrasena.isBlank()) {
            return null;
        }
        return usuarioRepository.findByCorreoIgnoreCase(correo.strip())
                .filter(usuario::isActivo)
                .filter(cuenta -> verificarContrasena(
                        contrasena,
                        cuenta.getContrasena()))
                .filter(this::perfilHabilitado)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public boolean perfilHabilitado(usuario cuenta) {
        return switch (cuenta.getRol()) {
            case "PACIENTE" -> pacienteRepository.findByUsuario_IdUsuario(cuenta.getIdUsuario())
                    .filter(perfil -> perfil.isActivo()).isPresent();
            case "PSICOLOGO" -> psicologoRepository.findByUsuario_IdUsuario(cuenta.getIdUsuario())
                    .filter(perfil -> perfil.isActivo()).isPresent();
            case "ADMINISTRADOR" -> true;
            default -> false;
        };
    }

    boolean correoEnUso(String correo, Integer idUsuario) {
        return usuarioRepository.existsByCorreoIgnoreCaseAndIdUsuarioNot(correo, idUsuario);
    }

    boolean validarClave(usuario cuenta, String actual) {
        return verificarContrasena(actual, cuenta.getContrasena());
    }

    void cambiarClave(usuario cuenta, String nueva) {
        cuenta.setContrasena(hashContrasena(nueva));
    }

    private String hashContrasena(String contrasena) {

        try {

            byte[] sal = new byte[16];

            new java.security.SecureRandom().nextBytes(sal);

            int iteraciones = 210_000;

            var especificacion =
                    new javax.crypto.spec.PBEKeySpec(
                            contrasena.toCharArray(),
                            sal,
                            iteraciones,
                            256);

            byte[] hash = javax.crypto.SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion)
                    .getEncoded();

            return "pbkdf2$" + iteraciones + "$"
                    + java.util.Base64.getEncoder()
                            .encodeToString(sal) + "$"
                    + java.util.Base64.getEncoder()
                            .encodeToString(hash);

        } catch (java.security.GeneralSecurityException e) {

            throw new IllegalStateException(
                    textos.get("mensaje.noFuePosibleProtegerLaContrasena"), e);
        }
    }

    private boolean verificarContrasena(
            String contrasena,
            String almacenada) {

        if (contrasena == null || almacenada == null) {
            return false;
        }

        try {

            String[] partes = almacenada.split("\\$");

            if (partes.length != 4
                    || !"pbkdf2".equals(partes[0])) {
                return false;
            }

            int iteraciones = Integer.parseInt(partes[1]);

            byte[] sal = java.util.Base64.getDecoder()
                    .decode(partes[2]);

            byte[] esperado = java.util.Base64.getDecoder()
                    .decode(partes[3]);

            var especificacion =
                    new javax.crypto.spec.PBEKeySpec(
                            contrasena.toCharArray(),
                            sal,
                            iteraciones,
                            esperado.length * 8);

            byte[] calculado = javax.crypto.SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion)
                    .getEncoded();

            return java.security.MessageDigest.isEqual(
                    esperado,
                    calculado);

        } catch (java.security.GeneralSecurityException
                | IllegalArgumentException e) {

            return false;
        }
    }
}
