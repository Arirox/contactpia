package com.contactpia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class ContactpiaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContactpiaApplication.class, args);
    }
}
