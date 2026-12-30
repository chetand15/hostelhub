package com.hostelhub.controller;

import com.hostelhub.dto.AllocateRoomRequest;
import com.hostelhub.dto.AllocationResponse;
import com.hostelhub.service.AllocationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AllocationResponse allocate(@Valid @RequestBody AllocateRoomRequest request) {
        return allocationService.allocateRoom(request.studentId(), request.roomId());
    }

    @PostMapping("/{id}/release")
    public AllocationResponse release(@PathVariable Long id) {
        return allocationService.releaseRoom(id);
    }

    @GetMapping("/active")
    public List<AllocationResponse> active() {
        return allocationService.listActiveAllocations();
    }
}