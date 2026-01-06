package com.example.DBFlow.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LandingUIController {
	
	@GetMapping("/landing")
	public String getLandingPage() {
		return "landing";
	}
}
