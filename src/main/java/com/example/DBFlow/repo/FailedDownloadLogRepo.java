package com.example.DBFlow.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.DBFlow.model.FailedDownloadLog;

@Repository
public interface FailedDownloadLogRepo extends JpaRepository<FailedDownloadLog, Long>{

}
