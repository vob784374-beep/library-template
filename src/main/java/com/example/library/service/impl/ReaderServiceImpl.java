package com.example.library.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.example.library.entity.Reader;
import com.example.library.repository.ReaderRepository;
import com.example.library.service.ReaderService;

@Service
public class ReaderServiceImpl implements ReaderService {

    @Autowired
    private ReaderRepository readerRepository;

    @Override
    public List<Reader> findAll() {
        return readerRepository.findAll();
    }

    @Override
    public Page<Reader> findAll(Pageable pageable) {
        return readerRepository.findAll(pageable);
    }

    @Override
    public Page<Reader> findByNameContainingOrEmailContaining(String name, String email, Pageable pageable) {
        return readerRepository.findByNameContainingOrEmailContaining(name, email, pageable);
    }

    @Override
    public Reader findById(Long id) {
        return readerRepository.findById(id).orElse(null);
    }

    @Override
    public Reader save(Reader reader) {
        return readerRepository.save(reader);
    }

    @Override
    public void deleteById(Long id) {
        readerRepository.deleteById(id);
    }

    @Override
    public long count() {
        return readerRepository.count();
    }
}
