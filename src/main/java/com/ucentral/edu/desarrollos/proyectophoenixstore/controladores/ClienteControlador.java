package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import com.ucentral.edu.desarrollos.proyectophoenixstore.auditoria.Auditable;
import com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion.LogAction;
import com.ucentral.edu.desarrollos.proyectophoenixstore.entidades.*;
import com.ucentral.edu.desarrollos.proyectophoenixstore.repositorios.*;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Controller
@RequestMapping("/cliente")
public class ClienteControlador {

    private final UsuarioRepositorio usuarioRepo;
    private final RolRepositorio rolRepo;
    private final PasswordEncoder passwordEncoder;
    private final ProductoRepositorio productoRepo;
    private final CategoriaRepositorio categoriaRepo;
    private final ClienteDetalleRepositorio clienteDetalleRepo;

    public ClienteControlador(
            UsuarioRepositorio usuarioRepo,
            RolRepositorio rolRepo,
            PasswordEncoder passwordEncoder,
            ProductoRepositorio productoRepo,
            CategoriaRepositorio categoriaRepo,
            ClienteDetalleRepositorio clienteDetalleRepo) {

        this.usuarioRepo = usuarioRepo;
        this.rolRepo = rolRepo;
        this.passwordEncoder = passwordEncoder;
        this.productoRepo = productoRepo;
        this.categoriaRepo = categoriaRepo;
        this.clienteDetalleRepo = clienteDetalleRepo;
    }

    // 🧾 FORMULARIO DE REGISTRO
    @Auditable(action = "Carga de formulario registro")
    @GetMapping("/registro")
    public String mostrarFormularioRegistro(Model model) {
        model.addAttribute("usuario", new Usuarios());
        model.addAttribute("rolCliente", rolRepo.findByNombre("CLIENTE"));
        return "cliente/registro";
    }

    @PostMapping("/registro")
    public String registrarCliente(@ModelAttribute("usuario") Usuarios usuario, Model model) {
        if (usuarioRepo.findByEmail(usuario.getEmail()).isPresent()) {
            model.addAttribute("error", "El correo ya está registrado.");
            return "cliente/registro";
        }

        Rol rolCliente = rolRepo.findByNombre("CLIENTE")
                .orElseThrow(() -> new RuntimeException("Rol CLIENTE no encontrado"));
        usuario.setRol(rolCliente);
        usuario.setPassword(passwordEncoder.encode(usuario.getPassword()));
        usuario.setEstado("ACTIVO");

        // 🔹 Guardamos el usuario primero
        Usuarios usuarioGuardado = usuarioRepo.save(usuario);

        // 🔹 Creamos el detalle del cliente vacío (sin dirección aún)
        ClienteDetalle detalle = ClienteDetalle.builder()
                .usuarios(usuarioGuardado)
                .direccion(null)
                .telefono(null)
                .ciudad(null)
                .puntosLealtad(0)
                .build();

        clienteDetalleRepo.save(detalle);

        model.addAttribute("mensaje", "Registro exitoso. Ahora puedes iniciar sesión.");
        return "login";
    }

    // 🏬 TIENDA (vista principal)
    @GetMapping("/store")
    @LogAction("El usuario visito la tienda")
    public String verTienda(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Long categoriaId,
            Model model) {

        List<Productos> productos;

        if (nombre != null && !nombre.isBlank()) {
            productos = productoRepo.findByNombreContainingIgnoreCase(nombre);
        } else if (categoriaId != null) {
            Categoria categoria = categoriaRepo.findById(categoriaId).orElse(null);
            if (categoria != null) {
                productos = productoRepo.findByCategoria(categoria);
            } else {
                productos = productoRepo.findAll();
            }
        } else {
            productos = productoRepo.findAll();
        }

        model.addAttribute("productos", productos);
        model.addAttribute("categorias", categoriaRepo.findAll());
        return "cliente/tienda";
    }

    // 🏷️ Filtrado por categoría
    @GetMapping("/categoria/{id}")
    @LogAction("El usuario filtro productos por categoria")
    public String filtrarPorCategoria(@PathVariable("id") Long id, Model model) {
        Categoria categoria = categoriaRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));

        List<Productos> productos = productoRepo.findByCategoria(categoria);

        model.addAttribute("productos", productos);
        model.addAttribute("categorias", categoriaRepo.findAll());
        model.addAttribute("categoriaSeleccionada", categoria);
        return "cliente/tienda";
    }

    // ============================
    // 🧍‍♂️ VERIFICAR DETALLE CLIENTE ANTES DEL PAGO
    // ============================
    @GetMapping("/verificar-detalle")
    public String verificarDetalleCliente(HttpSession session) {
        ClienteDetalle cliente = (ClienteDetalle) session.getAttribute("cliente");

        if (cliente == null) {
            log.warn("⚠️ No hay cliente autenticado en sesión");
            return "redirect:/login";
        }

        if (cliente.getDireccion() == null || cliente.getCiudad() == null || cliente.getTelefono() == null || cliente.getNumerodocumento() == null) {
            log.info("🟡 Cliente sin detalle completo, redirigiendo a formulario de datos personales...");
            return "redirect:/cliente/completar-detalle";
        }

        log.info("🟢 Cliente con detalle completo, procede al checkout");
        return "redirect:/pago/checkout";
    }

    // ============================
    // 📝 FORMULARIO PARA COMPLETAR DETALLE DEL CLIENTE
    // ============================
    @GetMapping("/completar-detalle")
    public String mostrarFormularioDetalle(HttpSession session, Model model) {
        ClienteDetalle cliente = (ClienteDetalle) session.getAttribute("cliente");

        if (cliente == null) {
            return "redirect:/login";
        }

        model.addAttribute("cliente", cliente);
        return "cliente/detalle-cliente";
    }

    @PostMapping("/guardar-detalle")
    public String guardarDetalleCliente(@ModelAttribute ClienteDetalle clienteForm, HttpSession session) {
        ClienteDetalle cliente = (ClienteDetalle) session.getAttribute("cliente");

        if (cliente == null) {
            return "redirect:/login";
        }

        cliente.setDireccion(clienteForm.getDireccion());
        cliente.setCiudad(clienteForm.getCiudad());
        cliente.setTelefono(clienteForm.getTelefono());
        cliente.setNumerodocumento(clienteForm.getNumerodocumento());

        clienteDetalleRepo.save(cliente);
        session.setAttribute("cliente", cliente);

        log.info("✅ Detalle de cliente actualizado correctamente (ID: {})", cliente.getId());
        return "redirect:/pago/checkout";
    }
}