package com.example.library.controller;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.library.entity.Category;
import com.example.library.service.CategoryService;

@Controller
@RequestMapping("/admin/categories")
public class CategoryController {

    private static final Logger logger = LoggerFactory.getLogger(CategoryController.class);

    @Autowired
    private CategoryService categoryService;

    @GetMapping
    public String listCategories(Model model, 
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "0") int page, 
            @RequestParam(defaultValue = "10") int size) {
        logger.info("Listing categories with search='{}', sort='{}', order='{}', page={}, size={}", 
            search, sort, order, page, size);
        
        Pageable pageable = PageRequest.of(page, size);
        Page<Category> categoryPage;
        
        if (search.isEmpty()) {
            categoryPage = categoryService.findAll(pageable);
        } else {
            categoryPage = categoryService.findByNameContaining(search, pageable);
        }
        
        // Get all categories for sorting
        List<Category> categories = categoryPage.getContent();
        
        // Apply sorting
        Comparator<Category> comparator = null;
        switch (sort.toLowerCase()) {
            case "name":
                comparator = Comparator.comparing(Category::getName, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "createdat":
                comparator = Comparator.comparing(Category::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            default:
                comparator = Comparator.comparing(Category::getName);
        }
        
        if ("desc".equals(order)) {
            comparator = comparator.reversed();
        }
        
        categories = categories.stream().sorted(comparator).collect(Collectors.toList());
        
        model.addAttribute("categories", categories);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", categoryPage.getTotalPages());
        model.addAttribute("search", search);
        model.addAttribute("sort", sort);
        model.addAttribute("order", order);
        model.addAttribute("entityClass", Category.class);
        
        logger.info("Returning {} categories for page {}", categories.size(), page);
        return "admin/categories";
    }

    @GetMapping("/new")
    public String newCategoryForm(Model model) {
        logger.info("Displaying new category form");
        model.addAttribute("category", new Category());
        return "admin/category-form";
    }

    @PostMapping
    public String saveCategory(@ModelAttribute Category category, RedirectAttributes redirectAttributes) {
        logger.info("Saving category: {}", category.getName());
        categoryService.save(category);
        logger.info("Category saved successfully, redirecting to list");
        redirectAttributes.addFlashAttribute("success", "Category saved successfully!");
        redirectAttributes.addFlashAttribute("successMessage", "categories.success.added");
        return "redirect:/admin/categories";
    }

    @GetMapping("/edit/{id}")
    public String editCategoryForm(@PathVariable Long id, Model model) {
        logger.info("Editing category with id: {}", id);
        Category category = categoryService.findById(id);
        if (category == null) {
            logger.error("Category with id {} not found for editing", id);
            return "redirect:/admin/categories";
        }
        model.addAttribute("category", category);
        return "admin/category-form";
    }

    @GetMapping("/view/{id}")
    public String viewCategory(@PathVariable Long id, Model model) {
        logger.info("Viewing category with id: {}", id);
        Category category = categoryService.findById(id);
        if (category == null) {
            logger.error("Category with id {} not found for viewing", id);
            return "redirect:/admin/categories";
        }
        model.addAttribute("category", category);
        return "admin/category-view";
    }

    @GetMapping("/delete/{id}")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        logger.info("Deleting category with id: {}", id);
        categoryService.deleteById(id);
        logger.info("Category deleted successfully, redirecting to list");
        redirectAttributes.addFlashAttribute("success", "Category deleted successfully!");
        redirectAttributes.addFlashAttribute("successMessage", "categories.success.deleted");
        return "redirect:/admin/categories";
    }
}
