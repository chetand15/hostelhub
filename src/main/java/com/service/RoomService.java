package com.hostelhub.service;

import com.hostelhub.dto.CreateRoomRequest;
import com.hostelhub.dto.RoomResponse;
import com.hostelhub.entity.Room;
import com.hostelhub.entity.RoomStatus;
import com.hostelhub.repository.RoomRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional
    public RoomResponse create(CreateRoomRequest request) {
        if (roomRepository.findByRoomNumber(request.roomNumber()).isPresent()) {
            throw new IllegalStateException("Room already exists: " + request.roomNumber());
        }

        Room room = new Room();
        room.setRoomNumber(request.roomNumber().trim());
        room.setCapacity(request.capacity());
        room.setOccupiedBeds(0);
        room.setStatus(RoomStatus.AVAILABLE);

        return toResponse(roomRepository.save(room));
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAll() {
        return roomRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        Room room = roomRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Room not found: " + id));
        return toResponse(room);
    }

    @Transactional
    public RoomResponse updateStatus(Long id, RoomStatus status) {
        Room room = roomRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Room not found: " + id));

        if (status == RoomStatus.AVAILABLE && room.getOccupiedBeds() >= room.getCapacity()) {
            throw new IllegalStateException("Cannot mark a full room as AVAILABLE");
        }
        room.setStatus(status);
        return toResponse(roomRepository.save(room));
    }

    @Transactional
    public void delete(Long id) {
        if (!roomRepository.existsById(id)) {
            throw new IllegalArgumentException("Room not found: " + id);
        }
        roomRepository.deleteById(id);
    }

    private RoomResponse toResponse(Room r) {
        return new RoomResponse(r.getId(), r.getRoomNumber(), r.getCapacity(), r.getOccupiedBeds(), r.getStatus());
    }
}