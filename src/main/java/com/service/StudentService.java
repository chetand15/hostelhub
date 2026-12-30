package com.hostelhub.service;

import com.hostelhub.dto.CreateStudentRequest;
import com.hostelhub.dto.StudentResponse;
import com.hostelhub.entity.Student;
import com.hostelhub.repository.StudentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional
    public StudentResponse create(CreateStudentRequest request) {
        if (studentRepository.findByRollNo(request.rollNo()).isPresent()) {
            throw new IllegalStateException("Roll number already exists: " + request.rollNo());
        }
        if (studentRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalStateException("Email already exists: " + request.email());
        }

        Student student = new Student();
        student.setRollNo(request.rollNo().trim());
        student.setName(request.name().trim());
        student.setEmail(request.email().trim());

        return toResponse(studentRepository.save(student));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> findAll() {
        return studentRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse findById(Long id) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Student not found: " + id));
        return toResponse(student);
    }

    @Transactional
    public StudentResponse update(Long id, CreateStudentRequest request) {
        Student student = studentRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Student not found: " + id));

        student.setRollNo(request.rollNo().trim());
        student.setName(request.name().trim());
        student.setEmail(request.email().trim());

        return toResponse(studentRepository.save(student));
    }

    @Transactional
    public void delete(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new IllegalArgumentException("Student not found: " + id);
        }
        studentRepository.deleteById(id);
    }

    private StudentResponse toResponse(Student s) {
        return new StudentResponse(s.getId(), s.getRollNo(), s.getName(), s.getEmail());
    }
}