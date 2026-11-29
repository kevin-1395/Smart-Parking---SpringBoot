package com.example.smartparking.dto;

import java.time.LocalDateTime;

public record ParkingResponse(
        Long ticketId,
        String vehicleNumber,
        String vehicleType,
        String spotNumber,
        String message,
        LocalDateTime entryTime
) {
}