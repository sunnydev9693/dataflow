package com.example.DBFlow.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ImageDownloadUIController {
	
	@GetMapping("/image-download")
    public String showForm() {
        return "image-download";
    }
	
	
}
