package com.example.DBFlow.unit.repo;

import org.springframework.stereotype.Service;

@Service
public class StudentService {
	
    private StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public Student getStudentById(Long id) {
        Student student = studentRepository.findById(id).get();
        if (student == null) {
            throw new RuntimeException("Student not found");
        }
        return student;
    }

    public Student createStudent(Student student) {
        return studentRepository.save(student);
    }
	
}
