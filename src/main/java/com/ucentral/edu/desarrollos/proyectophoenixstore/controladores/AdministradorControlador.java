package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdministradorControlador {

    @GetMapping("/inicio")
    public String inicioAdministrador() {
        return "administrador/inicio"; // -> templates/administrador/inicio.html
    }
}
