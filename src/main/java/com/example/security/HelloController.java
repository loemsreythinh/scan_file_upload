package com.example.security;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;


@RestController
public class HelloController {

    @GetMapping("/")
    public String info() {
        return "String Boot Application is Running Successfully";
    }

    @GetMapping("/api/info")
    public String cagegory() {
        return "test security user";
    }
}
