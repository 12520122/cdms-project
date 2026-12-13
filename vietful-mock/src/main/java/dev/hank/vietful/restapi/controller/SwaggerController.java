package dev.hank.vietful.restapi.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SwaggerController {
    @GetMapping(value = {"/swagger-ui.html", "/swagger-ui/", "/swagger-ui/index.html"}, produces = "text/html")
    ClassPathResource ui() {
        return new ClassPathResource("swagger-ui.html");
    }

    @GetMapping(value = "/v3/api-docs", produces = "application/json")
    ClassPathResource specification() {
        return new ClassPathResource("openapi.json");
    }
}
