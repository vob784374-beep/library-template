package com.example.library.service;

import com.example.library.entity.BorrowRecord;
import com.example.library.entity.Reader;
import com.example.library.repository.BorrowRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class BorrowRecordService {

    @Autowired
    private BorrowRecordRepository borrowRecordRepository;

    public List<BorrowRecord> findAll() {
        return borrowRecordRepository.findAll();
    }

    public Page<BorrowRecord> findAll(Pageable pageable) {
        return borrowRecordRepository.findAll(pageable);
    }

    public Optional<BorrowRecord> findById(Long id) {
        return borrowRecordRepository.findById(id);
    }

    public BorrowRecord save(BorrowRecord borrowRecord) {
        return borrowRecordRepository.save(borrowRecord);
    }

    public void deleteById(Long id) {
        borrowRecordRepository.deleteById(id);
    }

    public long count() {
        return borrowRecordRepository.count();
    }
    
    // Methods for BorrowService
    public List<BorrowRecord> findByReaderAndStatus(Reader reader, String status) {
        return borrowRecordRepository.findByReaderAndStatus(reader, status);
    }
    
    public List<BorrowRecord> findByStatusAndDueDateBefore(String status, LocalDateTime dueDate) {
        return borrowRecordRepository.findByStatusAndDueDateBefore(status, dueDate);
    }
    
    public List<BorrowRecord> findByStatusAndDueDateBetween(String status, LocalDateTime startDate, LocalDateTime endDate) {
        return borrowRecordRepository.findByStatusAndDueDateBetween(status, startDate, endDate);
    }
}
