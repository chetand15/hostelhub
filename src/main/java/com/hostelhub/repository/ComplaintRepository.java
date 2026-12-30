package com.hostelhub.repository;

import com.hostelhub.entity.Complaint;
import com.hostelhub.entity.ComplaintStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByStatus(ComplaintStatus status);
    List<Complaint> findByStudentId(Long studentId);
}