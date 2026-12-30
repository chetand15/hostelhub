package com.hostelhub.controller;

import com.hostelhub.dto.ComplaintResponse;
import com.hostelhub.dto.CreateComplaintRequest;
import com.hostelhub.dto.UpdateComplaintStatusRequest;
import com.hostelhub.entity.ComplaintStatus;
import com.hostelhub.service.ComplaintService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintResponse create(@Valid @RequestBody CreateComplaintRequest request) {
        return complaintService.create(request);
    }

    @GetMapping
    public List<ComplaintResponse> list(@RequestParam(required = false) ComplaintStatus status) {
        return complaintService.findAll(status);
    }

    @GetMapping("/{id}")
    public ComplaintResponse get(@PathVariable Long id) {
        return complaintService.findById(id);
    }

    @PatchMapping("/{id}/status")
    public ComplaintResponse updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateComplaintStatusRequest request
    ) {
        return complaintService.updateStatus(id, request);
    }
}