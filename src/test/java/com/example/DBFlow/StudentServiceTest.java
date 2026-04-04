package com.example.DBFlow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.example.DBFlow.unit.repo.Student;
import com.example.DBFlow.unit.repo.StudentRepository;
import com.example.DBFlow.unit.repo.StudentService;

public class StudentServiceTest {
	
	@Mock //Generate fake JAVA object for DB
    private StudentRepository studentRepository;

    @InjectMocks // Inject fake JAVA object into service
    private StudentService studentService;

    @BeforeEach // Junit annotation run before all test cases
    public void setUp() {
        MockitoAnnotations.openMocks(this);// Initiation of all Mockito annotation
    }
    
    //@Ignore -> Ignore test cases
    @Test
    public void testGetStudentById_Success() {
    	// GIVEN
    	Student student = new Student();
    	student.setId(1L);
    	student.setCourse("UG");
    	student.setName("Rahul");
    	//Set Mock behavior (Mockito framework)
    	when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        // WHEN -> call service layer method
    	Student result = studentService.getStudentById(1L);
    	// THEN -> Junit verify result
    	assertNotNull(result);
    	assertEquals("Rahul", result.getName());
    	
    	//Mockito verify repository called or not 
    	verify(studentRepository, times(1)).findById(1L);
    }
	
    @Test
    public void testGetStudentById_NotFound() {
        when(studentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> {
            studentService.getStudentById(1L);
        });
    }
    
    //@Ignore -> Ignore test cases
    @Test
    public void testCreateStudent() {
    	//Given
    	Student student = new Student();
    	student.setName("Amit");
    	student.setId(1L);
    	student.setCourse("PG");
        
    	when(studentRepository.save(student)).thenReturn(student);
    	//when
    	Student result = studentService.createStudent(student);
    	//then
    	assertEquals("Amit", result.getName());
    	
    	verify(studentRepository).save(student);
    }
    
    @Test
    public void testDeleteStudent() {
    	Student student = new Student();
    	student.setId(1L);
    	student.setName("Amit");
    	student.setCourse("UG");
    	
    	when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
    	Student result = studentService.getStudentById(1L);
    	assertNotNull(result);
    	assertEquals(student.getId(), result.getId());
    	
    	studentRepository.deleteById(1L);
    	verify(studentRepository, times(1)).deleteById(1L);
    	verify(studentRepository, times(1)).findById(1L);
    }
    
}







