package pk.aj.pasir_adamczyk_jakub;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class TestController {

    @GetMapping("/api/test")
    public String test() {
        return "Hello, World!";
    }

    @GetMapping("/api/info")
    public Map<String, String> info() {

        Map<String, String> data = new HashMap<>();

        data.put("appName", "Aplikacja Budżetowa");
        data.put("version", "1.0");
        data.put("message", "Witaj w aplikacji budżetowej stworzonej ze Spring Boot!");

        return data;
    }
}
