package com.example.library.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.example.library.entity.Reader;

public interface ReaderService {

    List<Reader> findAll();

    Page<Reader> findAll(Pageable pageable);

    Page<Reader> findByNameContainingOrEmailContaining(String name, String email, Pageable pageable);

    Reader findById(Long id);

    Reader save(Reader reader);

    void deleteById(Long id);

    long count();
}
