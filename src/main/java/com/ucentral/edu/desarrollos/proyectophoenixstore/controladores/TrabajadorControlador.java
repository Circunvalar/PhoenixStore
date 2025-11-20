package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/trabajador")
public class TrabajadorControlador {

    @GetMapping("/inicio")
    public String inicioTrabajador() {
        return "trabajador/inicio"; // -> templates/trabajador/inicio.html
    }
}
