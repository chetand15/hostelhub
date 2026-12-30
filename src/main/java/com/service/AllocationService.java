package com.hostelhub.service;

import com.hostelhub.dto.AllocationResponse;
import com.hostelhub.entity.Room;
import com.hostelhub.entity.RoomAllocation;
import com.hostelhub.entity.RoomStatus;
import com.hostelhub.entity.Student;
import com.hostelhub.repository.RoomAllocationRepository;
import com.hostelhub.repository.RoomRepository;
import com.hostelhub.repository.StudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AllocationService {

    private final StudentRepository studentRepository;
    private final RoomRepository roomRepository;
    private final RoomAllocationRepository allocationRepository;

    public AllocationService(
        StudentRepository studentRepository,
        RoomRepository roomRepository,
        RoomAllocationRepository allocationRepository
    ) {
        this.studentRepository = studentRepository;
        this.roomRepository = roomRepository;
        this.allocationRepository = allocationRepository;
    }

    @Transactional
    public AllocationResponse allocateRoom(Long studentId, Long roomId) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));

        if (allocationRepository.existsByStudentIdAndActiveTrue(studentId)) {
            throw new IllegalStateException("Student already has an active room allocation");
        }

        Room room = roomRepository.findByIdForUpdate(roomId)
            .orElseThrow(() -> new IllegalArgumentException("Room not found: " + roomId));

        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            throw new IllegalStateException("Room is under maintenance");
        }

        if (room.getOccupiedBeds() >= room.getCapacity()) {
            throw new IllegalStateException("Room is already full");
        }

        int nextOccupied = room.getOccupiedBeds() + 1;
        room.setOccupiedBeds(nextOccupied);
        room.setStatus(nextOccupied >= room.getCapacity() ? RoomStatus.FULL : RoomStatus.AVAILABLE);
        roomRepository.save(room);

        RoomAllocation allocation = new RoomAllocation();
        allocation.setStudent(student);
        allocation.setRoom(room);
        allocation.setActive(true);

        RoomAllocation saved = allocationRepository.save(allocation);
        return toResponse(saved);
    }

    @Transactional
    public AllocationResponse releaseRoom(Long allocationId) {
        RoomAllocation allocation = allocationRepository.findById(allocationId)
            .orElseThrow(() -> new IllegalArgumentException("Allocation not found: " + allocationId));

        if (!allocation.isActive()) {
            return toResponse(allocation);
        }

        Room room = roomRepository.findByIdForUpdate(allocation.getRoom().getId())
            .orElseThrow(() -> new IllegalArgumentException("Room not found"));

        allocation.setActive(false);
        int nextOccupied = Math.max(0, room.getOccupiedBeds() - 1);
        room.setOccupiedBeds(nextOccupied);
        if (room.getStatus() != RoomStatus.MAINTENANCE) {
            room.setStatus(nextOccupied < room.getCapacity() ? RoomStatus.AVAILABLE : RoomStatus.FULL);
        }

        roomRepository.save(room);
        return toResponse(allocationRepository.save(allocation));
    }

    @Transactional(readOnly = true)
    public List<AllocationResponse> listActiveAllocations() {
        return allocationRepository.findByActiveTrue().stream()
            .map(this::toResponse)
            .toList();
    }

    private AllocationResponse toResponse(RoomAllocation a) {
        return new AllocationResponse(
            a.getId(),
            a.getStudent().getId(),
            a.getStudent().getRollNo(),
            a.getRoom().getId(),
            a.getRoom().getRoomNumber(),
            a.getAllocatedOn(),
            a.isActive()
        );
    }
}