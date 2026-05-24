package com.asl.liquemix.config;

import com.asl.liquemix.entity.Admin;
import com.asl.liquemix.repository.AdminRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seeds a default admin on first boot when the admins table is empty.
 * Subsequent admins are created by adding new Flyway migrations.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class AdminSeeder {

    private static final String DEFAULT_EMAIL = "admin@liquemix.local";
    private static final String DEFAULT_PASSWORD = "Admin@1234";

    @Bean
    public ApplicationRunner seedAdmin(AdminRepository adminRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (adminRepository.count() > 0) return;
            Admin admin = new Admin();
            admin.setFirstName("Liquemix");
            admin.setLastName("Admin");
            admin.setEmail(DEFAULT_EMAIL);
            admin.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
            admin.setIsActive(true);
            adminRepository.save(admin);
            log.info("Seeded default admin {} (change the password immediately)", DEFAULT_EMAIL);
        };
    }
}
