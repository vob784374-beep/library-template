-- Database initialization script for library management system

-- Add avatar_id column if it doesn't exist (for existing databases)
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_id BIGINT;
ALTER TABLE users ADD FOREIGN KEY (avatar_id) REFERENCES file_resources(id);

-- Insert roles (MASTER > ADMIN > MANAGER > USER)
INSERT INTO roles (name) VALUES ('MASTER'), ('ADMIN'), ('MANAGER'), ('USER') ON DUPLICATE KEY UPDATE name = name;

-- Insert role_permissions for MASTER (role_id 1) - full access
INSERT INTO role_permissions (role_id, permissions) VALUES 
(1, 'VIEW_DASHBOARD'), (1, 'VIEW_BOOKS'), (1, 'EDIT_BOOKS'), (1, 'DELETE_BOOKS'),
(1, 'VIEW_READERS'), (1, 'EDIT_READERS'), (1, 'DELETE_READERS'),
(1, 'VIEW_BORROWS'), (1, 'EDIT_BORROWS'), (1, 'DELETE_BORROWS'),
(1, 'VIEW_CATEGORIES'), (1, 'EDIT_CATEGORIES'), (1, 'DELETE_CATEGORIES'),
(1, 'VIEW_REPORTS'), (1, 'VIEW_ANALYTICS'),
(1, 'MANAGE_USERS'), (1, 'MANAGE_ROLES'), (1, 'MANAGE_PERMISSIONS'), (1, 'MANAGE_SETTINGS');

-- Insert role_permissions for ADMIN (role_id 2)
INSERT INTO role_permissions (role_id, permissions) VALUES 
(2, 'VIEW_DASHBOARD'), (2, 'VIEW_BOOKS'), (2, 'EDIT_BOOKS'), (2, 'DELETE_BOOKS'),
(2, 'VIEW_READERS'), (2, 'EDIT_READERS'), (2, 'DELETE_READERS'),
(2, 'VIEW_BORROWS'), (2, 'EDIT_BORROWS'), (2, 'DELETE_BORROWS'),
(2, 'VIEW_CATEGORIES'), (2, 'EDIT_CATEGORIES'), (2, 'DELETE_CATEGORIES'),
(2, 'VIEW_REPORTS'), (2, 'VIEW_ANALYTICS'),
(2, 'MANAGE_USERS'), (2, 'MANAGE_ROLES'), (2, 'MANAGE_SETTINGS');

-- Insert role_permissions for MANAGER (role_id 3)
INSERT INTO role_permissions (role_id, permissions) VALUES 
(3, 'VIEW_DASHBOARD'), (3, 'VIEW_BOOKS'), (3, 'EDIT_BOOKS'), (3, 'DELETE_BOOKS'),
(3, 'VIEW_READERS'), (3, 'EDIT_READERS'), (3, 'DELETE_READERS'),
(3, 'VIEW_BORROWS'), (3, 'EDIT_BORROWS'), (3, 'DELETE_BORROWS'),
(3, 'VIEW_CATEGORIES'), (3, 'EDIT_CATEGORIES'), (3, 'DELETE_CATEGORIES'),
(3, 'VIEW_REPORTS'), (3, 'VIEW_ANALYTICS'),
(3, 'MANAGE_USERS');

-- Insert role_permissions for USER (role_id 4) - view only
INSERT INTO role_permissions (role_id, permissions) VALUES 
(4, 'VIEW_DASHBOARD'), (4, 'VIEW_BOOKS'), (4, 'VIEW_READERS'), (4, 'VIEW_BORROWS');

-- Insert users (BCrypt encoded passwords - password: master123 for all)
INSERT INTO users (username, password) VALUES
('master', '$2a$10$K7L1OJ45/4Y2nIvhRVpCe.FSmhDdWoXehVzJptJ/op0lLFdIuxfb2'),  -- MASTER role - password: master123
('admin', '$2a$10$K7L1OJ45/4Y2nIvhRVpCe.FSmhDdWoXehVzJptJ/op0lLFdIuxfb2'),  -- ADMIN role - password: master123
('manager', '$2a$10$K7L1OJ45/4Y2nIvhRVpCe.FSmhDdWoXehVzJptJ/op0lLFdIuxfb2'),  -- MANAGER role - password: master123
('user', '$2a$10$K7L1OJ45/4Y2nIvhRVpCe.FSmhDdWoXehVzJptJ/op0lLFdIuxfb2')  -- USER role - password: master123
ON DUPLICATE KEY UPDATE username = username;

-- Insert user_roles
INSERT INTO user_roles (user_id, role_id) VALUES
(1, 1),  -- owner has MASTER role
(2, 2),  -- admin has ADMIN role
(3, 3),  -- manager has MANAGER role
(4, 4)   -- user has USER role
ON DUPLICATE KEY UPDATE user_id = user_id;

-- Insert categories
INSERT INTO categories (name) VALUES
('Fiction'),
('Science Fiction'),
('History'),
('Technology'),
('Biography'),
('Romance'),
('Mystery')
ON DUPLICATE KEY UPDATE name = name;

-- Insert books with proper library data
INSERT INTO books (title, author, isbn, book_code, publisher, publication_year, edition, language, 
                   shelf_location, total_copies, available_copies, status) VALUES
('The Great Gatsby', 'F. Scott Fitzgerald', '978-0-7432-7356-5', 'BKN-2025-0001', 
 'Scribner', 1925, 1, 'English', 'A-101', 3, 3, 'AVAILABLE', 'PUBLISHED'),
('To Kill a Mockingbird', 'Harper Lee', '978-0-06-112008-4', 'BKN-2025-0002',
 'J.B. Lippincott', 1960, 2, 'English', 'A-102', 2, 2, 'AVAILABLE', 'PUBLISHED'),
('1984', 'George Orwell', '978-0-452-28423-4', 'BKN-2025-0003',
 'Signet Classic', 1949, 1, 'English', 'B-201', 5, 4, 'BORROWED', 'PUBLISHED'),
('Pride and Prejudice', 'Jane Austen', '978-0-14-143951-8', 'BKN-2025-0004',
 'Penguin Classics', 1813, 1, 'English', 'A-103', 2, 2, 'AVAILABLE', 'PUBLISHED'),
('The Catcher in the Rye', 'J.D. Salinger', '978-0-316-76948-0', 'BKN-2025-0005',
 'Little, Brown and Company', 1951, 1, 'English', 'B-202', 3, 3, 'AVAILABLE', 'PUBLISHED'),
('Clean Code', 'Robert C. Martin', '978-0-13-235088-4', 'BKN-2025-0006',
 'Prentice Hall', 2008, 1, 'English', 'C-301', 2, 1, 'AVAILABLE', 'PUBLISHED'),
('Introduction to Algorithms', 'Thomas H. Cormen', '978-0-26-203384-8', 'BKN-2025-0007',
 'MIT Press', 2009, 3, 'English', 'C-302', 3, 3, 'AVAILABLE', 'PUBLISHED'),
('Sapiens: A Brief History of Humankind', 'Yuval Noah Harari', '978-0-06-231609-7', 'BKN-2025-0008',
 'Harper', 2015, 1, 'English', 'D-401', 4, 4, 'AVAILABLE', 'PUBLISHED')
ON DUPLICATE KEY UPDATE title = title;

-- Insert book-category relationships
INSERT INTO book_categories (book_id, category_id) VALUES
(1, 1), (2, 1), (3, 2), (4, 6), (5, 1), (6, 4), (7, 4), (8, 3)
ON DUPLICATE KEY UPDATE book_id = book_id;

-- Insert readers with membership information
INSERT INTO readers (name, email, phone, membership_number, membership_type, 
                    membership_start_date, membership_expiry_date, status, max_books_allowed, 
                    current_books_count, fines, address) VALUES
('John Doe', 'john.doe@example.com', '123-456-7890', 'LIB-2025-0001', 'STUDENT',
 '2025-01-01', '2026-01-01', 'ACTIVE', 5, 2, 0.00, '123 University Ave'),
('Jane Smith', 'jane.smith@example.com', '098-765-4321', 'LIB-2025-0002', 'FACULTY',
 '2025-01-15', '2026-01-15', 'ACTIVE', 10, 1, 0.00, '456 College Road'),
('Bob Johnson', 'bob.johnson@example.com', '555-123-4567', 'LIB-2025-0003', 'PUBLIC',
 '2025-02-01', '2026-02-01', 'ACTIVE', 3, 1, 15000.00, '789 Main Street')
ON DUPLICATE KEY UPDATE name = name;

-- Insert borrow_records
INSERT INTO borrow_records (book_id, reader_id, user_id, borrow_date, due_date, actual_return_date, 
                           status, renewal_count, fine_amount) VALUES
(1, 1, 3, '2025-01-20 10:00:00', '2025-02-03 10:00:00', NULL, 'BORROWED', 0, 0.00),
(2, 2, 3, '2025-01-22 14:00:00', '2025-02-05 14:00:00', NULL, 'BORROWED', 1, 0.00)
ON DUPLICATE KEY UPDATE book_id = book_id;
