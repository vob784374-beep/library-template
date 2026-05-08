package com.example.library.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.library.entity.Reader;

import java.util.List;

@Repository
public interface ReaderRepository extends JpaRepository<Reader, Long> {

    Page<Reader> findByNameContainingOrEmailContaining(String name, String email, Pageable pageable);
    
    List<Reader> findByStatus(String status);
}
