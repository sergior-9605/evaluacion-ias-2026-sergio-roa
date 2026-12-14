package com.ias.evaluacion.support;

import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.SafeText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Controlador que existe solo en pruebas, para verificar la protección transversal (cabeceras, XSS, errores). */
@RestController
public class EchoTestController {

    public record EchoRequest(@NotBlank @SafeText String texto) {
    }

    @PostMapping("/test/eco")
    public EchoRequest echo(@Valid @RequestBody EchoRequest request) {
        return request;
    }

    @GetMapping("/test/eco")
    public String search(@RequestParam("q") @SafeText String query) {
        return "ok";
    }
}
