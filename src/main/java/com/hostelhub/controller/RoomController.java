package com.hostelhub.controller;

import com.hostelhub.dto.CreateRoomRequest;
import com.hostelhub.dto.RoomResponse;
import com.hostelhub.entity.RoomStatus;
import com.hostelhub.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(@Valid @RequestBody CreateRoomRequest request) {
        return roomService.create(request);
    }

    @GetMapping
    public List<RoomResponse> list() {
        return roomService.findAll();
    }

    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @PatchMapping("/{id}/status")
    public RoomResponse updateStatus(@PathVariable Long id, @RequestParam RoomStatus status) {
        return roomService.updateStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        roomService.delete(id);
    }
}