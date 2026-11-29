package com.example.smartparking.dto;

import com.example.smartparking.model.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CheckInRequest(

        @NotBlank(message = "Vehicle number is required")
        @Pattern(
                regexp = "^[A-Za-z0-9-]{4,15}$",
                message = "Invalid vehicle number"
        )
        String vehicleNumber,

        @NotNull(message = "Vehicle type is required")
        VehicleType vehicleType

) {
}