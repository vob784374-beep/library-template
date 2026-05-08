package com.example.library.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.example.library.entity.Category;

public interface CategoryService {

    List<Category> findAll();

    Page<Category> findAll(Pageable pageable);

    Page<Category> findByNameContaining(String name, Pageable pageable);

    Category findById(Long id);

    Category save(Category category);

    void deleteById(Long id);
}
