package com.bohoang.decision.web.controller;

import com.bohoang.decision.domain.enums.ApplicationType;
import com.bohoang.decision.domain.enums.EconomicStatus;
import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.RoomStatus;
import com.bohoang.decision.service.DataManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "2. Input Data Management (Buildings, Rooms, Students, Applications)")
public class DataManagementController {

    private final DataManagementService dataService;

    @GetMapping("/buildings")
    @Operation(summary = "List all dormitory buildings")
    public List<DataManagementService.BuildingDto> listBuildings() {
        return dataService.listBuildings();
    }

    @PostMapping("/buildings")
    @Operation(summary = "Create a dormitory building")
    public DataManagementService.BuildingDto createBuilding(@Valid @RequestBody DataManagementService.BuildingDto dto) {
        return dataService.createBuilding(dto);
    }

    @PutMapping("/buildings/{buildingId}")
    @Operation(summary = "Update a dormitory building")
    public DataManagementService.BuildingDto updateBuilding(
            @PathVariable int buildingId,
            @Valid @RequestBody DataManagementService.BuildingDto dto) {
        return dataService.updateBuilding(buildingId, dto);
    }

    @DeleteMapping("/buildings/{buildingId}")
    @Operation(summary = "Delete a dormitory building if not referenced by approved plans or active renewals")
    public ResponseEntity<Void> deleteBuilding(@PathVariable int buildingId) {
        dataService.deleteBuilding(buildingId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/rooms")
    @Operation(summary = "List and filter dormitory rooms")
    public List<DataManagementService.RoomDto> listRooms(
            @RequestParam(required = false) Integer buildingId,
            @RequestParam(required = false) Gender genderType,
            @RequestParam(required = false) RoomStatus status,
            @RequestParam(required = false) Boolean isAccessible,
            @RequestParam(required = false) BigDecimal maxPrice) {
        return dataService.listRooms(buildingId, genderType, status, isAccessible, maxPrice);
    }

    @PostMapping("/rooms")
    @Operation(summary = "Create a dormitory room")
    public DataManagementService.RoomDto createRoom(@Valid @RequestBody DataManagementService.RoomDto dto) {
        return dataService.createRoom(dto);
    }

    @PutMapping("/rooms/{roomId}")
    @Operation(summary = "Update a dormitory room (capacity, reserved slots, status, price, accessibility)")
    public DataManagementService.RoomDto updateRoom(
            @PathVariable int roomId,
            @Valid @RequestBody DataManagementService.RoomDto dto) {
        return dataService.updateRoom(roomId, dto);
    }

    @DeleteMapping("/rooms/{roomId}")
    @Operation(summary = "Delete a dormitory room if not referenced by approved plans or renewal/transfer apps")
    public ResponseEntity<Void> deleteRoom(@PathVariable int roomId) {
        dataService.deleteRoom(roomId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/students")
    @Operation(summary = "List and filter students with academic records")
    public List<DataManagementService.StudentDto> listStudents(
            @RequestParam(required = false) Gender gender,
            @RequestParam(required = false) EconomicStatus economicStatus,
            @RequestParam(required = false) Boolean needsAccessible,
            @RequestParam(required = false) String search) {
        return dataService.listStudents(gender, economicStatus, needsAccessible, search);
    }

    @PutMapping("/students")
    @Operation(summary = "Create or update a student along with their academic record")
    public DataManagementService.StudentDto upsertStudent(@Valid @RequestBody DataManagementService.StudentDto dto) {
        return dataService.upsertStudent(dto);
    }

    @DeleteMapping("/students/{studentId}")
    @Operation(summary = "Delete a student and cascade draft applications if not in an approved plan")
    public ResponseEntity<Void> deleteStudent(@PathVariable String studentId) {
        dataService.deleteStudent(studentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/periods/{periodId}/applications")
    @Operation(summary = "List and filter applications for a registration period")
    public List<DataManagementService.ApplicationDto> listApplications(
            @PathVariable int periodId,
            @RequestParam(required = false) ApplicationType type,
            @RequestParam(required = false) Gender gender,
            @RequestParam(required = false) EconomicStatus economicStatus,
            @RequestParam(required = false) Boolean isValid,
            @RequestParam(required = false) String search) {
        return dataService.listApplications(periodId, type, gender, economicStatus, isValid, search);
    }

    @PostMapping("/periods/{periodId}/applications")
    @Operation(summary = "Submit a new application for a period")
    public DataManagementService.ApplicationDto createApplication(
            @PathVariable int periodId,
            @Valid @RequestBody DataManagementService.ApplicationDto dto) {
        return dataService.createApplication(periodId, dto);
    }

    @PutMapping("/applications/{applicationId}")
    @Operation(summary = "Update an existing application")
    public DataManagementService.ApplicationDto updateApplication(
            @PathVariable int applicationId,
            @Valid @RequestBody DataManagementService.ApplicationDto dto) {
        return dataService.updateApplication(applicationId, dto);
    }

    @DeleteMapping("/applications/{applicationId}")
    @Operation(summary = "Delete an application if not part of an approved plan")
    public ResponseEntity<Void> deleteApplication(@PathVariable int applicationId) {
        dataService.deleteApplication(applicationId);
        return ResponseEntity.noContent().build();
    }
}
