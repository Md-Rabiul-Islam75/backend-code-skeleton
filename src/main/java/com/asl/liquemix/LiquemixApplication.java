package com.asl.liquemix;

import com.asl.liquemix.utils.DotenvLoader;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LiquemixApplication {
    public static void main(String[] args) {
        DotenvLoader.loadDotenv(); // Load .env file
        SpringApplication.run(LiquemixApplication.class, args);
    }
}
