package com.example.library.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.example.library.entity.Category;
import com.example.library.repository.BookRepository;
import com.example.library.repository.CategoryRepository;
import com.example.library.service.CategoryService;

@Service
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;
    
    @Autowired
    private BookRepository bookRepository;

    @Override
    public List<Category> findAll() {
        List<Category> categories = categoryRepository.findAll();
        categories.forEach(this::setBookCount);
        return categories;
    }

    @Override
    public Page<Category> findAll(Pageable pageable) {
        Page<Category> categoryPage = categoryRepository.findAll(pageable);
        categoryPage.forEach(this::setBookCount);
        return categoryPage;
    }

    @Override
    public Page<Category> findByNameContaining(String name, Pageable pageable) {
        Page<Category> categoryPage = categoryRepository.findByNameContaining(name, pageable);
        categoryPage.forEach(this::setBookCount);
        return categoryPage;
    }

    @Override
    public Category findById(Long id) {
        Category category = categoryRepository.findById(id).orElse(null);
        if (category != null) {
            setBookCount(category);
        }
        return category;
    }

    private void setBookCount(Category category) {
        Long count = bookRepository.countByCategoryId(category.getId());
        category.setBookCount(count != null ? count.intValue() : 0);
    }

    @Override
    public Category save(Category category) {
        return categoryRepository.save(category);
    }

    @Override
    public void deleteById(Long id) {
        categoryRepository.deleteById(id);
    }
}
