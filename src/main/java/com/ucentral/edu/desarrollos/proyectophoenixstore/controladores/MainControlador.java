package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import com.ucentral.edu.desarrollos.proyectophoenixstore.auditoria.Auditable;
import com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion.LogAction;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.ClienteDetalle;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.Usuarios;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.ClienteDetalleRepositorio;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.UsuarioRepositorio;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Slf4j
@Controller
public class MainControlador {

    private final UsuarioRepositorio usuarioRepo;
    private final ClienteDetalleRepositorio clienteDetalleRepo;

    public MainControlador(UsuarioRepositorio usuarioRepo, ClienteDetalleRepositorio clienteDetalleRepo) {
        this.usuarioRepo = usuarioRepo;
        this.clienteDetalleRepo = clienteDetalleRepo;
    }

    @GetMapping("/")
    @LogAction("El usuario accedio a la pagina principal")
    public String home() {
        return "index"; // Página pública
    }

    @GetMapping("/login")
    @LogAction("El usuario accedio al login")
    public String login() {
        return "login"; // Vista del login universal
    }

    @Auditable(action = "Redireccion por rol")
    @GetMapping("/redirectByRole")
    @LogAction("El usuario fue loggeado al sistema")
    public String redirectByRole(Authentication auth, HttpSession session) {
        System.out.println("🟢 Entrando a redirectByRole...");

        if (auth == null) {
            System.out.println("🔴 Authentication es null, usuario no autenticado.");
            return "redirect:/login";
        }

        String email = ((User) auth.getPrincipal()).getUsername();
        Usuarios usuario = usuarioRepo.findByEmail(email)
                .orElse(null);

        if (usuario != null) {
            // 🔹 Guardar usuario en sesión
            session.setAttribute("usuario", usuario);

            // 🔹 Si es cliente, también guarda su detalle
            if (usuario.getRol().getNombre().equalsIgnoreCase("CLIENTE")) {
                ClienteDetalle detalle = clienteDetalleRepo.findById(usuario.getId()).orElse(null);
                session.setAttribute("cliente", detalle);
                System.out.println("✅ Cliente y detalle cargados en sesión.");
            } else {
                session.removeAttribute("cliente");
            }
        } else {
            System.out.println("⚠️ No se encontró el usuario con email: " + email);
        }

        String role = auth.getAuthorities().iterator().next().getAuthority();
        System.out.println("👤 Usuario autenticado con rol: " + role);

        switch (role) {
            case "ROLE_ADMINISTRADOR":
                return "redirect:/admin/inicio";
            case "ROLE_CLIENTE":
                return "redirect:/cliente/store";
            case "ROLE_LOGISTICA":
                return "redirect:/logistica/inicio";
            case "ROLE_TRABAJADOR":
                return "redirect:/trabajador/inicio";
            default:
                return "redirect:/";
        }
    }

    @GetMapping("/logout")
    @LogAction("El usuario cerro sesion")
    public String logout(HttpSession session) {
        try {
            if (session != null) {
                Object usuario = session.getAttribute("usuario");
                if (usuario != null) {
                    log.info("👋 Cerrando sesión del usuario: {}", usuario);
                }
                session.invalidate(); // 🔒 Elimina toda la sesión
            }
            log.info("✅ Sesión cerrada correctamente.");
        } catch (Exception e) {
            log.error("❌ Error cerrando sesión: {}", e.getMessage(), e);
        }

        // Redirige al login con mensaje opcional
        return "redirect:/login?logout=true";
    }
}
