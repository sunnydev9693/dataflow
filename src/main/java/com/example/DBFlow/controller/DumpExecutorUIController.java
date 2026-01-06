package com.example.DBFlow.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.DBFlow.service.SqlExecutionService;

@Controller
@RequestMapping("/dump-ui")
public class DumpExecutorUIController {
	
	@Autowired private SqlExecutionService executor;
	//http://localhost:9090/dump-ui
	@GetMapping
    public String showForm() {
        return "dump-form";
    }

    @PostMapping
    public String executeSql(@RequestParam("folderPath") String folderPath, Model model) {
        try {
            executor.executeSqlFilesInFolder(folderPath);
            model.addAttribute("message", "SQL files executed successfully.");
        } catch (Exception e) {
            model.addAttribute("message", "Error: " + e.getMessage());
        }
        return "dump-form";
    }
	
}
