package com.example.DBFlow.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.DBFlow.service.SqlExecutionService;

@RestController
@RequestMapping("api/v1/dump/")
public class DumpExecutorController {
	
	@Autowired private SqlExecutionService executor;
	
	@PostMapping("execute-sql-folder")
    public ResponseEntity<List<String>> executeSqlFromFolder(@RequestParam("folderPath") String folderPath) {
        try {
        	executor.executeSqlFilesInFolder(folderPath);
            return ResponseEntity.ok(List.of("SQL files executed successfully."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(List.of("Error: " + e.getMessage()));
        }
    }
	
	
}














