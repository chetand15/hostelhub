package com.hostelhub.service;

import com.hostelhub.dto.ComplaintResponse;
import com.hostelhub.dto.CreateComplaintRequest;
import com.hostelhub.dto.UpdateComplaintStatusRequest;
import com.hostelhub.entity.Complaint;
import com.hostelhub.entity.ComplaintStatus;
import com.hostelhub.entity.Room;
import com.hostelhub.entity.Student;
import com.hostelhub.repository.ComplaintRepository;
import com.hostelhub.repository.RoomRepository;
import com.hostelhub.repository.StudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComplaintService {
    private final ComplaintRepository complaintRepository;
    private final StudentRepository studentRepository;
    private final RoomRepository roomRepository;

    public ComplaintService(ComplaintRepository complaintRepository, StudentRepository studentRepository, RoomRepository roomRepository) {
        this.complaintRepository = complaintRepository;
        this.studentRepository = studentRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional
    public ComplaintResponse create(CreateComplaintRequest request) {
        Student student = studentRepository.findById(request.studentId()).orElseThrow(() -> new IllegalArgumentException("Student not found: " + request.studentId()));
        Room room = request.roomId() == null ? null : roomRepository.findById(request.roomId()).orElseThrow(() -> new IllegalArgumentException("Room not found: " + request.roomId()));
        Complaint complaint = new Complaint();
        complaint.setStudent(student);
        complaint.setRoom(room);
        complaint.setCategory(request.category());
        complaint.setDescription(request.description().trim());
        complaint.setStatus(ComplaintStatus.OPEN);
        return toResponse(complaintRepository.save(complaint));
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> findAll(ComplaintStatus status) {
        List<Complaint> items = status == null ? complaintRepository.findAll() : complaintRepository.findByStatus(status);
        return items.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ComplaintResponse findById(Long id) {
        Complaint complaint = complaintRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Complaint not found: " + id));
        return toResponse(complaint);
    }

    @Transactional
    public ComplaintResponse updateStatus(Long id, UpdateComplaintStatusRequest request) {
        Complaint complaint = complaintRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Complaint not found: " + id));
        ComplaintStatus current = complaint.getStatus();
        if (current == ComplaintStatus.RESOLVED) { throw new IllegalStateException("Cannot modify a complaint that is already " + current); }
        complaint.setStatus(request.status());
        if (request.resolutionNotes() != null) { complaint.setResolutionNotes(request.resolutionNotes().trim()); }
        return toResponse(complaintRepository.saveAndFlush(complaint));
    }

    private ComplaintResponse toResponse(Complaint c) {
        Room room = c.getRoom();
        return new ComplaintResponse(c.getId(), c.getStudent().getId(), c.getStudent().getRollNo(), room != null ? room.getId() : null, room != null ? room.getRoomNumber() : null, c.getCategory(), c.getStatus(), c.getDescription(), c.getResolutionNotes(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
