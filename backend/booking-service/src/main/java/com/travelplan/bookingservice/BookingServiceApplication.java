package com.travelplan.bookingservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import lombok.RequiredArgsConstructor;

@SpringBootApplication
// @RequiredArgsConstructor
public class BookingServiceApplication {

    private final String youssef = "";

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
        System.out.println("====================================>");
    }

}
