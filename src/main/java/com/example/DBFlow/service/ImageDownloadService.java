package com.example.DBFlow.service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.commons.io.FileUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.DBFlow.ExceptionHandler.NotFoundException;
import com.example.DBFlow.model.FailedDownloadLog;
import com.example.DBFlow.repo.FailedDownloadLogRepo;

@Service
public class ImageDownloadService {
	
	@Autowired private FailedDownloadLogRepo failedDownloadRepo;
	@Autowired private SimpMessagingTemplate template;
	
	public Map<String, Object> startDownloadingProfileSignature(String profileDir, String signatureDir,
			Integer imageType, MultipartFile excelFile) throws IOException {
		
		Boolean profileFlage = false, signatureFlage = false;
		
		if(imageType.equals(1)) {
			profileFlage = true; signatureFlage = true;
		}else if(imageType.equals(2)) {
			profileFlage = true;
		}else if(imageType.equals(3)) {
			signatureFlage = true;
		}
		
		LocalTime startTime = LocalTime.now();
		Map<String,Object> totalStatus = new LinkedHashMap<>();
		if(excelFile.getOriginalFilename().endsWith(".xlsx")) {
			
			List<String> profilesURL = new ArrayList<>();
			List<String> signaturesURL = new ArrayList<>();
			
			String profileURL = "https://exam.prsuuniv.in/ftpwebapps/prsu/resources/studentdata/users/profileimage/";
            String signatureURL = "https://exam.prsuuniv.in/ftpwebapps/prsu/resources/studentdata/users/profilesignature/";
            
            Workbook workbook = new XSSFWorkbook(excelFile.getInputStream());
	        Sheet sheet = workbook.getSheetAt(0);
            
	        DataFormatter formatter = new DataFormatter();
			for(int i = 1; i <= sheet.getLastRowNum(); i++) {
				Row row = sheet.getRow(i);
				if (row == null) {continue;}
				
				String profileImageName = null, signatureImageName = null;
				if (profileFlage) {
			        Cell profileCell = row.getCell(0);
			        profileImageName = formatter.formatCellValue(profileCell).trim();
			        if (!profileImageName.isEmpty()) {
			            profilesURL.add(profileImageName);
			        }
			    }
				if (signatureFlage) {
			        Cell signatureCell = row.getCell(1);
			        signatureImageName = formatter.formatCellValue(signatureCell).trim();
			        if (!signatureImageName.isEmpty()) {
			            signaturesURL.add(signatureImageName);
			        }
			    }
			}
			workbook.close();
			
			//creating data for total file
			Integer totalProfile = profilesURL.size();
			Integer totalSignature = signaturesURL.size();
			List<LinkedHashMap<String, String>> fileList = new ArrayList<>();
			if(profileFlage && signatureFlage) {
				LinkedHashMap<String, String> profileMap = new LinkedHashMap<>();
			    profileMap.put("Type", "Profile");
			    profileMap.put("Total", totalProfile.toString());
			    fileList.add(profileMap);
			    LinkedHashMap<String, String> signatureMap = new LinkedHashMap<>();
			    signatureMap.put("Type", "Signature");
			    signatureMap.put("Total", totalSignature.toString());
			    fileList.add(signatureMap);
			}else if(profileFlage && !signatureFlage) {
				LinkedHashMap<String, String> profileMap = new LinkedHashMap<>();
			    profileMap.put("Type", "Profile");
			    profileMap.put("Total", totalProfile.toString());
			    fileList.add(profileMap);
			}else if(signatureFlage && !profileFlage) {
				LinkedHashMap<String, String> signatureMap = new LinkedHashMap<>();
			    signatureMap.put("Type", "Signature");
			    signatureMap.put("Total", totalSignature.toString());
			    fileList.add(signatureMap);
			}
			template.convertAndSend("/topic/image-files", fileList);
			
			failedDownloadRepo.deleteAll();
			
			AtomicInteger profileSuccess = new AtomicInteger(0);
			AtomicInteger profileFail = new AtomicInteger(0);
			AtomicInteger signatureSuccess = new AtomicInteger(0);
			AtomicInteger signatureFail = new AtomicInteger(0);
			AtomicLong lastSentTime = new AtomicLong(0);
			
			ExecutorService executor = Executors.newFixedThreadPool(8);
			try {
				if(profileFlage) {
					for (String p : profilesURL) {
					    executor.submit(() -> {
					        boolean success = downloadWithRetry(profileURL + p,profileDir + File.separator + p, 3);
		
					        if (success) {
					        	profileSuccess.incrementAndGet();
					        } else {
					        	profileFail.incrementAndGet();
					        }
		
					        long now = System.currentTimeMillis();
					        long last = lastSentTime.get();
		
					        if(now - last > 500 || (profileSuccess.get() + profileFail.get()) == totalProfile) {
								Map<String, Object> payload = new HashMap<>();
			                    payload.put("Type", "Profile");
			                    payload.put("Success", profileSuccess.get());
			                    payload.put("Fail", profileFail.get());
			                    template.convertAndSend("/topic/download-progress", payload);
			                    lastSentTime.set(now);
		             	   }
					    });
					}
				}
				
				if(signatureFlage) {
					for (String s : signaturesURL) {
					    executor.submit(() -> {
					        boolean success = downloadWithRetry(signatureURL + s,signatureDir + File.separator + s, 3);
		
					        if (success) {
					            signatureSuccess.incrementAndGet();
					        } else {
					            signatureFail.incrementAndGet();
					        }
		
					        long now = System.currentTimeMillis();
					        long last = lastSentTime.get();
		
					        if (now - last > 500 || (signatureSuccess.get() + signatureFail.get()) == totalSignature) {
					            Map<String, Object> payload = new HashMap<>();
					            payload.put("Type", "Signature");
					            payload.put("Success", signatureSuccess.get());
					            payload.put("Fail", signatureFail.get());
					            template.convertAndSend("/topic/download-progress", payload);
					            lastSentTime.set(now);
					        }
					    });
					}
				}
				
				executor.shutdown();
				executor.awaitTermination(2, TimeUnit.MINUTES);
			}catch(Exception e) {
			}
			finally {
				executor.shutdown();
			}

			LocalTime endTime = LocalTime.now();
			Duration duration = Duration.between(startTime, endTime);
			
			totalStatus.put("Total Profile", profilesURL.size());
			totalStatus.put("Total Profile Downloaded", profileSuccess.get());
			totalStatus.put("Total Profile Fail", profileFail.get());
			totalStatus.put("Total Signature", signaturesURL.size());
			totalStatus.put("Total Signature Downloaded", signatureSuccess.get());
			totalStatus.put("Total Signature Fail", signatureFail.get());
			totalStatus.put("Total Time", 
					String.valueOf((duration.toMinutes()/60) +" min : "+ (duration.toSeconds() % 60)+" sec"));
			
		}else
			throw new NotFoundException("Only .xlsx files are allowed.");
		
		return totalStatus;
	}
	
	//file download with retry
	private Boolean downloadWithRetry(String urlStr, String filePath, int retry) {
		for (int i = 1; i <= retry; i++) {
			try {
				URL url = new URL(urlStr);
	            HttpURLConnection con = (HttpURLConnection) url.openConnection();
	            con.setConnectTimeout(5000); // 5 sec
	            con.setReadTimeout(5000);   // 5 sec
	            con.setRequestMethod("GET");
	            try (InputStream in = con.getInputStream();
	                FileOutputStream out = new FileOutputStream(filePath)) {
	                byte[] buffer = new byte[8192];
	                int len;
	                while ((len = in.read(buffer)) != -1) {
	                    out.write(buffer, 0, len);
	                }
	            }
	            return true;
	        } catch (Exception e) {
	            if (i == retry) {
	            	failedDownloadRepo.save(FailedDownloadLog.builder()
	                            .fileName(filePath)
	                            .errorMessage(e.getMessage())
	                            .build()
	                );
	            }
	            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
	        }
	    }
	    return false;
    }
	
	//file download only
	private void downloadImage(String url, String localPath, AtomicInteger success, AtomicInteger fail) {
        try {
            FileUtils.copyURLToFile(new URL(url), new File(localPath), 5000, 5000);
            success.incrementAndGet();
        } catch (Exception e) {
        	fail.incrementAndGet();
        	failedDownloadRepo.save(FailedDownloadLog.builder()
        			.fileName(localPath).errorMessage(e.getMessage()).build());
        }
    }


	public Map<String, Integer> startDownloadingOLDProfileSignature(String profileDir, String signatureDir,
			Integer imageType, MultipartFile excelFile) throws IOException {

		Map<String,Integer> totalStatus = new LinkedHashMap<>();
		if(excelFile.getOriginalFilename().endsWith(".xlsx")) {
			List<String> profilesURL = new ArrayList<>();
			List<String> signaturesURL = new ArrayList<>();
			
			String profileURL = "https://exam.prsuuniv.in/ftpwebapps/prsu/resources/studentdata/users/profileimage/";
            String signatureURL = "https://exam.prsuuniv.in/ftpwebapps/prsu/resources/studentdata/users/profilesignature/";
            String profileOLDURL = "http://www.prsuuniv.in/ftpwebapps/prsu/resources/studentdata/users/profileimage/";
            String signatureOLDURL = "http://www.prsuuniv.in/ftpwebapps/prsu/resources/studentdata/users/profilesignature/";
            
            Workbook workbook = new XSSFWorkbook(excelFile.getInputStream());
	        Sheet sheet = workbook.getSheetAt(0);
            
	        DataFormatter formatter = new DataFormatter();
			for(int i = 1; i <= sheet.getLastRowNum(); i++) {
				Row row = sheet.getRow(i);
				if (row == null) {continue;}
				
				String profileImageName = null, signatureImageName = null;
			    Cell profileCell = row.getCell(0);
			    profileImageName = formatter.formatCellValue(profileCell).trim();
			    if (!profileImageName.isEmpty()) {
			        profilesURL.add(profileImageName);
			    Cell signatureCell = row.getCell(1);
			    signatureImageName = formatter.formatCellValue(signatureCell).trim();
			    if (!signatureImageName.isEmpty()) {
			        signaturesURL.add(signatureImageName);
			    }
			}
			workbook.close();
			
			//creating data for total file
			Integer totalProfile = profilesURL.size();
			Integer totalSignature = signaturesURL.size();
			List<LinkedHashMap<String, String>> fileList = new ArrayList<>();
			
			LinkedHashMap<String, String> profileMap = new LinkedHashMap<>();
			profileMap.put("Type", "Profile");
			profileMap.put("Total", totalProfile.toString());
			fileList.add(profileMap);
			LinkedHashMap<String, String> signatureMap = new LinkedHashMap<>();
			signatureMap.put("Type", "Signature");
			signatureMap.put("Total", totalSignature.toString());
			fileList.add(signatureMap);
			
			template.convertAndSend("/topic/image-files", fileList);
			
			failedDownloadRepo.deleteAll();
			
			AtomicInteger profileSuccess = new AtomicInteger(0);
			AtomicInteger profileFail = new AtomicInteger(0);
			AtomicInteger signatureSuccess = new AtomicInteger(0);
			AtomicInteger signatureFail = new AtomicInteger(0);
			AtomicLong lastSentTime = new AtomicLong(0);
			
			profilesURL.parallelStream().forEach(
				p -> {
				if(!checkImage(profileOLDURL +"\\" + p)) {
					downloadImage(profileURL + p, profileDir +"\\" + p, profileSuccess, profileFail);
					Long now = System.currentTimeMillis();
	             	Long last = lastSentTime.get();
	             	   
	             	if(now - last > 500 || (profileSuccess.get() + profileFail.get()) == totalProfile) {
						Map<String, Object> payload = new HashMap<>();
		                payload.put("Type", "Profile");
		                payload.put("Success", profileSuccess);
		                payload.put("Fail", profileFail);
		                template.convertAndSend("/topic/download-progress", payload);
		                lastSentTime.set(now);
	             	}
				}
			});
			
			signaturesURL.parallelStream().forEach(
				p -> {
				if(!checkImage(signatureOLDURL +"\\" + p)) {
					downloadImage(signatureURL + p, signatureDir +"\\" + p, signatureSuccess, signatureFail);
					Long now = System.currentTimeMillis();
	             	Long last = lastSentTime.get();
	             	if(now - last > 500 || (signatureSuccess.get() + signatureFail.get()) == totalSignature) {
						Map<String, Object> payload = new HashMap<>();
		                payload.put("Type", "Signature");
		                payload.put("Success", signatureSuccess);
		                payload.put("Fail", signatureFail);
		                template.convertAndSend("/topic/download-progress", payload);
		                lastSentTime.set(now);
	             	}
				}
			});
			
			totalStatus.put("Total Profile", profilesURL.size());
			totalStatus.put("Total Profile Downloaded", profileSuccess.get());
			totalStatus.put("Total Profile Fail", profileFail.get());
			totalStatus.put("Total Signature", signaturesURL.size());
			totalStatus.put("Total Signature Downloaded", signatureSuccess.get());
			totalStatus.put("Total Signature Fail", signatureFail.get());
		}
		}else
			throw new NotFoundException("Only .xlsx files are allowed.");
		
		return totalStatus;
	}

	private Boolean checkImage(String urlString) {
	    HttpURLConnection con = null;
	    try {
	        con = (HttpURLConnection) new URL(urlString).openConnection();
	        con.setRequestMethod("HEAD");
	        con.setConnectTimeout(5000);
	        con.setReadTimeout(5000);
	        con.setInstanceFollowRedirects(true);

	        int responseCode = con.getResponseCode();
	        return responseCode >= 200 && responseCode < 400;
	    } catch (Exception e) {
	        failedDownloadRepo.save(FailedDownloadLog.builder().fileName(urlString).errorMessage(e.getMessage()).build());
	        return false;
	    } finally {
	        if (con != null) {
	            con.disconnect();
	        }
	    }
	}
}




