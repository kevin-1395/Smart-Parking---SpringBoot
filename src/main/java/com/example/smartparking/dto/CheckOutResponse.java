package com.example.smartparking.dto;

import java.time.LocalDateTime;

public record CheckOutResponse(
        Long ticketId,
        String vehicleNumber,
        String spotNumber,
        LocalDateTime entryTime,
        LocalDateTime exitTime,
        long parkedHours,
        double parkingFee,
        String message
) {
}