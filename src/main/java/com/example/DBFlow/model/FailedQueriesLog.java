package com.example.DBFlow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Table(name ="failed_queries_log")
@NoArgsConstructor
@AllArgsConstructor
public class FailedQueriesLog {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String fileName;
	@Column(length = 2000)
	private String query;
	@Column(length = 2000)
	private String errorMessage;
	
}
