package com.userhub.users.web.controller.ui;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves index.html at "/" as UTF-8. Boot's welcome page went through a view, and external Tomcat then
 * answered ISO-8859-1, which broke the emoji.
 */
@Controller
public class IndexController {

    private static final Resource INDEX = new ClassPathResource("static/index.html");
    private static final MediaType HTML_UTF8 = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    @GetMapping("/")
    public ResponseEntity<Resource> index() {
        return ResponseEntity.ok().contentType(HTML_UTF8).body(INDEX);
    }
}
