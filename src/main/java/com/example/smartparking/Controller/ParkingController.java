package com.example.smartparking.controller;

import com.example.smartparking.dto.AvailabilityResponse;
import com.example.smartparking.dto.CheckInRequest;
import com.example.smartparking.dto.CheckOutResponse;
import com.example.smartparking.dto.ParkingResponse;
import com.example.smartparking.model.ParkingTicket;
import com.example.smartparking.service.ParkingService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    /**
     * Vehicle entry.
     */
    @PostMapping("/check-in")
    public ResponseEntity<ParkingResponse> checkIn(
            @Valid @RequestBody CheckInRequest request) {

        ParkingResponse response =
                parkingService.checkIn(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /**
     * Vehicle exit.
     */
    @PostMapping("/check-out/{vehicleNumber}")
    public ResponseEntity<CheckOutResponse> checkOut(
            @PathVariable String vehicleNumber) {

        CheckOutResponse response =
                parkingService.checkOut(vehicleNumber);

        return ResponseEntity.ok(response);
    }

    /**
     * Current parking spot availability.
     */
    @GetMapping("/availability")
    public ResponseEntity<List<AvailabilityResponse>> getAvailability() {

        return ResponseEntity.ok(
                parkingService.getAvailability()
        );
    }

    /**
     * List currently parked vehicles.
     */
    @GetMapping("/active")
    public ResponseEntity<List<ParkingTicket>> getActiveParking() {

        return ResponseEntity.ok(
                parkingService.getActiveParking()
        );
    }
}