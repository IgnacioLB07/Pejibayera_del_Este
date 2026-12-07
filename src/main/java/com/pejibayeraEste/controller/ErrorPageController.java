package com.pejibayeraEste.controller;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Controller
public class ErrorPageController {

    @GetMapping("/error/403")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesoDenegado(Model model) {
        model.addAttribute("mensaje", "No tiene permiso para acceder a esta sección.");
        return "error/403";
    }
}
