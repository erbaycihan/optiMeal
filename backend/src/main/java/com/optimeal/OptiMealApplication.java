package com.optimeal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// OptiMeal Spring Boot uygulamasının ana başlangıç sınıfını ve otomatik yapılandırma mekanizmasını tanımlar.
@SpringBootApplication
public class OptiMealApplication {

    // Uygulama konteynerini ve gömülü web sunucusunu başlatan ana giriş metodudur.
    public static void main(String[] args) {
        SpringApplication.run(OptiMealApplication.class, args);
    }
}
