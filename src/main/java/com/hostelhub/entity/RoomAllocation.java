package com.hostelhub.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "room_allocations")
public class RoomAllocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false)
    private LocalDate allocatedOn = LocalDate.now();

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }
    public LocalDate getAllocatedOn() { return allocatedOn; }
    public void setAllocatedOn(LocalDate allocatedOn) { this.allocatedOn = allocatedOn; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}