package com.ucentral.edu.desarrollos.proyectophoenixstore.controladores;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/logistica")
public class LogisticaControlador {

    @GetMapping("/inicio")
    public String inicioLogistica() {
        return "logistica/inicio";
    }
}
