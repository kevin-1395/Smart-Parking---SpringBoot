package com.example.smartparking.service;

import com.example.smartparking.dto.AvailabilityResponse;
import com.example.smartparking.dto.CheckInRequest;
import com.example.smartparking.dto.CheckOutResponse;
import com.example.smartparking.dto.ParkingResponse;
import com.example.smartparking.exception.ResourceNotFoundException;
import com.example.smartparking.model.ParkingTicket;
import com.example.smartparking.model.SpotType;
import com.example.smartparking.model.VehicleType;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class ParkingService {

    private final JdbcTemplate jdbcTemplate;

    public ParkingService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final Map<VehicleType, Double> HOURLY_RATES = Map.of(
            VehicleType.MOTORCYCLE, 20.0,
            VehicleType.CAR, 40.0,
            VehicleType.BUS, 80.0
    );

    private final RowMapper<ParkingTicket> ticketRowMapper =
            (rs, rowNum) -> {
                ParkingTicket ticket = new ParkingTicket();

                ticket.setId(rs.getLong("id"));
                ticket.setVehicleNumber(rs.getString("vehicle_number"));
                ticket.setVehicleType(
                        VehicleType.valueOf(rs.getString("vehicle_type"))
                );
                ticket.setSpotId(rs.getLong("spot_id"));
                ticket.setSpotNumber(rs.getString("spot_number"));
                ticket.setEntryTime(
                        rs.getTimestamp("entry_time").toLocalDateTime()
                );

                if (rs.getTimestamp("exit_time") != null) {
                    ticket.setExitTime(
                            rs.getTimestamp("exit_time").toLocalDateTime()
                    );
                }

                double fee = rs.getDouble("parking_fee");
                if (!rs.wasNull()) {
                    ticket.setParkingFee(fee);
                }

                return ticket;
            };

    /**
     * Vehicle check-in.
     *
     * The lock row serializes allocation transactions so two requests
     * cannot allocate the same available spot concurrently.
     */
    @Transactional
    public ParkingResponse checkIn(CheckInRequest request) {

        String vehicleNumber =
                request.vehicleNumber().trim().toUpperCase();

        VehicleType vehicleType = request.vehicleType();

        // Acquire the parking-lot lock for this transaction.
        jdbcTemplate.queryForObject(
                "SELECT id FROM parking_lot_lock WHERE id = 1 FOR UPDATE",
                Long.class
        );

        // Prevent duplicate active parking sessions.
        Integer activeCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM parking_tickets
                WHERE vehicle_number = ?
                  AND exit_time IS NULL
                """,
                Integer.class,
                vehicleNumber
        );

        if (activeCount != null && activeCount > 0) {
            throw new IllegalStateException(
                    "This vehicle is already parked"
            );
        }

        // Find the smallest available compatible spot.
        List<Map<String, Object>> spots = jdbcTemplate.queryForList(
                """
                SELECT id, spot_number, spot_type
                FROM parking_spots
                WHERE occupied = FALSE
                  AND (
                      (? = 'MOTORCYCLE')
                      OR
                      (? = 'CAR' AND spot_type IN ('COMPACT', 'LARGE'))
                      OR
                      (? = 'BUS' AND spot_type = 'LARGE')
                  )
                ORDER BY
                    CASE spot_type
                        WHEN 'MOTORCYCLE' THEN 1
                        WHEN 'COMPACT' THEN 2
                        WHEN 'LARGE' THEN 3
                    END,
                    id
                LIMIT 1
                """,
                vehicleType.name(),
                vehicleType.name(),
                vehicleType.name()
        );

        if (spots.isEmpty()) {
            throw new IllegalStateException(
                    "No suitable parking spot is available"
            );
        }

        Map<String, Object> selectedSpot = spots.get(0);

        Long spotId = ((Number) selectedSpot.get("ID")).longValue();
        String spotNumber = (String) selectedSpot.get("SPOT_NUMBER");

        LocalDateTime entryTime = LocalDateTime.now();

        // Mark the spot as occupied.
        int updatedRows = jdbcTemplate.update(
                """
                UPDATE parking_spots
                SET occupied = TRUE
                WHERE id = ?
                  AND occupied = FALSE
                """,
                spotId
        );

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Unable to allocate parking spot. Please retry."
            );
        }

        // Create the parking ticket.
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    """
                    INSERT INTO parking_tickets
                    (
                        vehicle_number,
                        vehicle_type,
                        spot_id,
                        entry_time,
                        exit_time,
                        parking_fee
                    )
                    VALUES (?, ?, ?, ?, NULL, NULL)
                    """,
                    Statement.RETURN_GENERATED_KEYS
            );

            ps.setString(1, vehicleNumber);
            ps.setString(2, vehicleType.name());
            ps.setLong(3, spotId);
            ps.setTimestamp(
                    4,
                    java.sql.Timestamp.valueOf(entryTime)
            );

            return ps;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();

        if (generatedId == null) {
            throw new IllegalStateException(
                    "Unable to generate parking ticket"
            );
        }

        return new ParkingResponse(
                generatedId.longValue(),
                vehicleNumber,
                vehicleType.name(),
                spotNumber,
                "Vehicle checked in successfully",
                entryTime
        );
    }

    /**
     * Vehicle check-out and parking fee calculation.
     */
    @Transactional
    public CheckOutResponse checkOut(String vehicleNumber) {

        String normalizedNumber =
                vehicleNumber.trim().toUpperCase();

        // Acquire the same lock used during check-in.
        jdbcTemplate.queryForObject(
                "SELECT id FROM parking_lot_lock WHERE id = 1 FOR UPDATE",
                Long.class
        );

        List<ParkingTicket> tickets = jdbcTemplate.query(
                """
                SELECT
                    t.id,
                    t.vehicle_number,
                    t.vehicle_type,
                    t.spot_id,
                    s.spot_number,
                    t.entry_time,
                    t.exit_time,
                    t.parking_fee
                FROM parking_tickets t
                JOIN parking_spots s ON s.id = t.spot_id
                WHERE t.vehicle_number = ?
                  AND t.exit_time IS NULL
                """,
                ticketRowMapper,
                normalizedNumber
        );

        if (tickets.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No active parking session found for vehicle: "
                            + normalizedNumber
            );
        }

        ParkingTicket ticket = tickets.get(0);

        LocalDateTime exitTime = LocalDateTime.now();

        long durationSeconds = Duration.between(
                ticket.getEntryTime(),
                exitTime
        ).getSeconds();

        // Minimum one hour; every started hour is charged.
        long parkedHours = Math.max(
                1,
                (durationSeconds + 3599) / 3600
        );

        double hourlyRate = HOURLY_RATES.get(ticket.getVehicleType());
        double parkingFee = parkedHours * hourlyRate;

        // Close the parking ticket.
        jdbcTemplate.update(
                """
                UPDATE parking_tickets
                SET exit_time = ?, parking_fee = ?
                WHERE id = ?
                  AND exit_time IS NULL
                """,
                java.sql.Timestamp.valueOf(exitTime),
                parkingFee,
                ticket.getId()
        );

        // Release the parking spot.
        jdbcTemplate.update(
                """
                UPDATE parking_spots
                SET occupied = FALSE
                WHERE id = ?
                """,
                ticket.getSpotId()
        );

        return new CheckOutResponse(
                ticket.getId(),
                ticket.getVehicleNumber(),
                ticket.getSpotNumber(),
                ticket.getEntryTime(),
                exitTime,
                parkedHours,
                parkingFee,
                "Vehicle checked out successfully"
        );
    }

    /**
     * Get availability for every spot type.
     */
    public List<AvailabilityResponse> getAvailability() {

        return Arrays.stream(SpotType.values())
                .map(spotType -> {

                    Integer total = jdbcTemplate.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM parking_spots
                            WHERE spot_type = ?
                            """,
                            Integer.class,
                            spotType.name()
                    );

                    Integer occupied = jdbcTemplate.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM parking_spots
                            WHERE spot_type = ?
                              AND occupied = TRUE
                            """,
                            Integer.class,
                            spotType.name()
                    );

                    int totalCount = total == null ? 0 : total;
                    int occupiedCount = occupied == null ? 0 : occupied;

                    return new AvailabilityResponse(
                            spotType.name(),
                            totalCount,
                            occupiedCount,
                            totalCount - occupiedCount
                    );
                })
                .toList();
    }

    /**
     * Get all vehicles currently parked.
     */
    public List<ParkingTicket> getActiveParking() {

        return jdbcTemplate.query(
                """
                SELECT
                    t.id,
                    t.vehicle_number,
                    t.vehicle_type,
                    t.spot_id,
                    s.spot_number,
                    t.entry_time,
                    t.exit_time,
                    t.parking_fee
                FROM parking_tickets t
                JOIN parking_spots s ON s.id = t.spot_id
                WHERE t.exit_time IS NULL
                ORDER BY t.entry_time
                """,
                ticketRowMapper
        );
    }
}