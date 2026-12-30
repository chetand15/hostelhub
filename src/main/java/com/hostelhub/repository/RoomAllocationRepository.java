package com.hostelhub.repository;

import com.hostelhub.entity.RoomAllocation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomAllocationRepository extends JpaRepository<RoomAllocation, Long> {
    boolean existsByStudentIdAndActiveTrue(Long studentId);
    List<RoomAllocation> findByActiveTrue();
}