# Smart Parking Lot Management System

A backend REST API application built using Java 17, Spring Boot 3, Gradle, and H2 Database.

## Features
- Vehicle check-in and check-out management.
- Supports Motorcycle, Car, and Bus.
- Automatic parking spot allocation based on vehicle size.
- Prioritizes smaller compatible parking spots.
- Calculates parking fees based on parking duration.
- Minimum one-hour parking charge.
- Real-time parking spot availability.
- Displays currently parked vehicles.
- Database transactions and locking to prevent duplicate spot allocation.

## REST API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/parking/check-in` | Register vehicle entry |
| POST | `/api/parking/check-out/{vehicleNumber}` | Register vehicle exit and calculate fee |
| GET | `/api/parking/availability` | View parking spot availability |
| GET | `/api/parking/active` | View currently parked vehicles |

## Run the Application

```bash
./gradlew clean build
./gradlew bootRun
```

Server runs at `http://localhost:8080`.

Use Postman or cURL to test the REST APIs. This project provides backend functionality only; no frontend UI is included.