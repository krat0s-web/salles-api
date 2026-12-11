package fr.hemissi.salles.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class Home {
    /** La racine du site renvoie vers la documentation interactive. */
    @GetMapping("/")
    String home() { return "redirect:/swagger-ui.html"; }
}
