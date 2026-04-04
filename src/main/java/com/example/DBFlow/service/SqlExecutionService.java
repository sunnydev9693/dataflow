package com.example.DBFlow.service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.example.DBFlow.model.FailedQueriesLog;
import com.example.DBFlow.repo.FailedQueryLogRepo;

@Service
public class SqlExecutionService {
	
	@Autowired private DataSource dataSource;
	@Autowired private FailedQueryLogRepo logRepo;
	@Autowired private SimpMessagingTemplate template;
	
	private static final Logger logger = LogManager.getLogger(SqlExecutionService.class);
	
	public void executeSqlFilesInFolder(String folderPath) throws Exception {
        File folder = new File(folderPath);
        logger.info("Starting SQL execution from folder: {} DateTime: {}", folderPath, LocalDateTime.now());

        if (!folder.exists() || !folder.isDirectory()) {
            throw new RuntimeException("Invalid folder path: " + folderPath);
        }
        
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        
        File[] sqlFiles = folder.listFiles((dir, name) -> {
        	File file = new File(dir, name);
        	LocalDate fileDate = Instant.ofEpochMilli(file.lastModified())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();
        	boolean stauts = name.toLowerCase().endsWith(".sql") && fileDate.toString().equals(today);
        	return stauts;
        });
        
        if (sqlFiles == null || sqlFiles.length == 0) {
            throw new RuntimeException("No .sql files found in folder: " + folderPath);
        }

        //call web socket for list of files
        List<String> fileList = Arrays.stream(sqlFiles).map(File::getName).collect(Collectors.toList());
        template.convertAndSend("/topic/sql-files", fileList);

        try {
            deleteAllLogs();
            for (File sqlFile : sqlFiles) {
                logger.info("Processing file: {}", sqlFile.getName());
                
                Map<String, List<String>> queries = splitSqlFile(sqlFile);
                
                queries.get("DDL").stream().forEach(query -> {
                	if (query.trim().isEmpty()) return;
                	try (Connection conn = dataSource.getConnection();
                		Statement stmt = conn.createStatement()) {
                	    stmt.execute(query);
                	    conn.setAutoCommit(true);
                	} catch (SQLException e) {
                	   logger.error("Failed query in file {}: {}", sqlFile.getName(), e.getMessage());
                	   storeFailedQuery(sqlFile.getName(), query, e.getMessage());
                	}
                });
                
                AtomicInteger successCount = new AtomicInteger(0);
                AtomicInteger failCount = new AtomicInteger(0);
                AtomicLong lastSentTime = new AtomicLong(0);
                
                queries.get("DML").parallelStream().forEach(query -> {
                	if (query.trim().isEmpty()) return;
                	
                	try (Connection conn = dataSource.getConnection();
                		Statement stmt = conn.createStatement()) {
                	    stmt.execute(query);
                	    conn.setAutoCommit(true);
                	    successCount.incrementAndGet();
                	        
                	    // for web socket --- Send per-query progress for this table ---
                	    Long now = System.currentTimeMillis();
                	    Long last = lastSentTime.get();
                	    Integer tablesucess = (int)((successCount.get() + 1) * 100.0) / queries.get("DML").size();
                	    Integer tablefail = (int)((failCount.get() + 1) * 100.0) / queries.get("DML").size();
                	    if(now - last > 1000 || (tablesucess + tablefail) == 100) {
	                        Map<String, Object> payload = new HashMap<>();
	                        payload.put("table", sqlFile.getName());
	                        payload.put("success", tablesucess);
	                        payload.put("fail", tablefail);
	                        template.convertAndSend("/topic/sql-progress", payload);
	                        lastSentTime.set(now);
                	    }    
                	    // 
                        
                	} catch (SQLException e) {
                	    failCount.incrementAndGet();
                	    logger.error("Failed query in file {}: {}", sqlFile.getName(), e.getMessage());
                	    storeFailedQuery(sqlFile.getName(), query, e.getMessage());
                	}
                	
                });
                logger.info("Completed file {}: {} success, {} failed", sqlFile.getName(), successCount, failCount);
            }
        } catch (Exception e) {
            logger.error("Database execution failed", e);
            throw new RuntimeException(e);
        }
    }

    /** Split SQL file by semicolons */
    private Map<String, List<String>> splitSqlFile(File file) throws IOException {
    	Map<String, List<String>> sqlMap = new HashMap<>();
        sqlMap.put("DDL", new ArrayList<>());
        sqlMap.put("DML", new ArrayList<>());
        StringBuilder sb = new StringBuilder();
        
        try (BufferedReader reader = Files.newBufferedReader(file.toPath())) {
          String line;
          while ((line = reader.readLine()) != null) {
           	sb.append(line).append("\n");
           	if (line.trim().endsWith(";")) {
               String query = sb.toString().trim();
               String lowerQuery = query.toLowerCase();
                    
               if (lowerQuery.startsWith("insert") || lowerQuery.startsWith("update") || lowerQuery.startsWith("delete")) {
                   	sqlMap.get("DML").add(query);
               } else {
                  sqlMap.get("DDL").add(query);
               }
                  sb.setLength(0);
               }
            }
            //last query do not end with semicolon
           if (sb.length() > 0) {
             String query = sb.toString().trim();
             String lowerQuery = query.toLowerCase();
             if (lowerQuery.startsWith("insert") || lowerQuery.startsWith("update") ||
                lowerQuery.startsWith("delete")) {
             	sqlMap.get("DML").add(query);
             } else {
              	sqlMap.get("DDL").add(query);
             }
           }
        }
        return sqlMap;
    }

    /** Store failed query in table */
    private void storeFailedQuery(String fileName, String query, String errorMessage) {
      FailedQueriesLog logs = new FailedQueriesLog();
      logs.setErrorMessage(errorMessage);
      logs.setFileName(fileName);
      logs.setQuery(query);
      logRepo.save(logs);
    }
    
    //delete all Logs
    private void deleteAllLogs() {
    	logRepo.deleteAllInBatch();
    }
	
}
