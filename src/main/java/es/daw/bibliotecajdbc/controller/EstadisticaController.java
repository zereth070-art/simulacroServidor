package es.daw.bibliotecajdbc.controller;

import es.daw.bibliotecajdbc.service.AutorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/estadisticas")
@RequiredArgsConstructor
public class EstadisticaController {

    private final AutorService autorService;



    @GetMapping
    public String listarEstadisticasAutor(Model model) {
        model.addAttribute("estadisticas", autorService.estadisticas());
        return "estadisticas";
    }
}
