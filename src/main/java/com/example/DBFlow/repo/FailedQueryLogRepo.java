package com.example.DBFlow.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.DBFlow.model.FailedQueriesLog;

@Repository
public interface FailedQueryLogRepo extends JpaRepository<FailedQueriesLog, Long>{

}
