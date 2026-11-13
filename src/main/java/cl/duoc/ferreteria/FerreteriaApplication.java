package cl.duoc.ferreteria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Los usuarios viven en MySQL y se validan con JWT: se desactiva el usuario "user" con clave generada que crea Spring Security.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FerreteriaApplication {

    public static void main(String[] args) {
        SpringApplication.run(FerreteriaApplication.class, args);
    }
}
