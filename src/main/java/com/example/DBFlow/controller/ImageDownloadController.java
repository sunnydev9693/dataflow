package com.example.DBFlow.controller;

import java.io.IOException;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.DBFlow.service.ImageDownloadService;

@RestController
@RequestMapping("api/v1/image")
public class ImageDownloadController {
	
	@Autowired ImageDownloadService imageService;
	
	@PostMapping(value = "/download/profile-signature", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String,Object>> downloadImages(
    		@RequestParam("profileDir") String profileDir,
    		@RequestParam("signatureDir") String signatureDir,
    		@RequestParam("imageType") Integer imageType,
			@RequestPart("excelFile") MultipartFile excelFile) throws IOException, InterruptedException{
        
	    Map<String, Object> response =
	            imageService.startDownloadingProfileSignature(profileDir, signatureDir, imageType, excelFile);
	    
	    return ResponseEntity.ok(response);
    }
	
	@PostMapping(value = "/download/old-profile-signature", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String,Integer>> downloadOLDImages(
    		@RequestParam("profileDir") String profileDir,
    		@RequestParam("signatureDir") String signatureDir,
    		@RequestParam("imageType") Integer imageType,
			@RequestPart("excelFile") MultipartFile excelFile) throws IOException{
        
	    Map<String, Integer> response =
	            imageService.startDownloadingOLDProfileSignature(profileDir, signatureDir, imageType, excelFile);
	    
	    return ResponseEntity.ok(response);
    }
	
}















