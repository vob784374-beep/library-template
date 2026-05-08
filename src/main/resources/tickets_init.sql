-- Manual SQL to create tickets table and insert sample data
-- Run this in your MySQL database (library_db)

-- Create tickets table
CREATE TABLE IF NOT EXISTS tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    borrow_record_id BIGINT,
    
    -- Subject for search/display
    subject VARCHAR(255),
    
    -- Book information (denormalized for reporting)
    book_title VARCHAR(255),
    book_author VARCHAR(255),
    book_isbn VARCHAR(255),
    book_code VARCHAR(255),
    book_image_path VARCHAR(255),
    
    -- Reader information (denormalized)
    reader_name VARCHAR(255),
    reader_email VARCHAR(255),
    reader_phone VARCHAR(255),
    reader_user_code VARCHAR(255),
    
    -- Staff information
    user_name VARCHAR(255),
    user_avatar_path VARCHAR(255),
    
    -- Date information
    borrow_date DATETIME,
    due_date DATETIME,
    return_date DATETIME,
    
    -- Fee breakdown
    rental_fee DECIMAL(10,2) DEFAULT 0.00,
    late_fee DECIMAL(10,2) DEFAULT 0.00,
    other_fee DECIMAL(10,2) DEFAULT 0.00,
    total_price DECIMAL(10,2) DEFAULT 0.00,
    
    -- Status and timestamps
    status VARCHAR(50) DEFAULT 'OPEN',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    -- Notes
    notes TEXT,
    
    FOREIGN KEY (borrow_record_id) REFERENCES borrow_records(id)
);

-- Insert sample tickets
INSERT INTO tickets (borrow_record_id, subject, book_title, book_author, book_isbn, book_code, book_image_path,
                    reader_name, reader_email, reader_phone, reader_user_code,
                    user_name, user_avatar_path, borrow_date, due_date, return_date,
                    rental_fee, late_fee, other_fee, total_price, status, created_at, notes) VALUES
-- Ticket for on-time return (no fine)
(4, 'Pride and Prejudice - On-time Return', 'Pride and Prejudice', 'Jane Austen', '978-0-14-143951-8', 'BKN-2025-0004', NULL,
 'Bob Johnson', 'bob.johnson@example.com', '555-123-4567', 'LIB-2025-0003',
 'Admin User', NULL, '2025-01-15 11:00:00', '2025-01-29 11:00:00', '2025-01-28 16:00:00',
 5000.00, 0.00, 0.00, 5000.00, 'RESOLVED', '2025-01-28 16:00:00', 'Book returned on time'),

-- Ticket for late return (with fine)
(5, 'The Catcher in the Rye - Late Return', 'The Catcher in the Rye', 'J.D. Salinger', '978-0-316-76948-0', 'BKN-2025-0005', NULL,
 'Jane Smith', 'jane.smith@example.com', '098-765-4321', 'LIB-2025-0002',
 'Staff Member', NULL, '2025-01-05 10:00:00', '2025-01-19 10:00:00', '2025-01-25 14:00:00',
 5000.00, 25000.00, 0.00, 30000.00, 'RESOLVED', '2025-01-25 14:00:00', 'Late return by 6 days'),

-- Ticket for lost book (high fine)
(6, 'Clean Code - Lost Book', 'Clean Code', 'Robert C. Martin', '978-0-13-235088-4', 'BKN-2025-0006', NULL,
 'Bob Johnson', 'bob.johnson@example.com', '555-123-4567', 'LIB-2025-0003',
 'Librarian', NULL, '2024-12-01 10:00:00', '2024-12-15 10:00:00', NULL,
 5000.00, 50000.00, 45000.00, 100000.00, 'PENDING', '2024-12-16 10:00:00', 'Book lost, replacement cost charged'),

-- Ticket for overdue book (pending)
(3, '1984 - Overdue', '1984', 'George Orwell', '978-0-452-28423-4', 'BKN-2025-0003', NULL,
 'John Doe', 'john.doe@example.com', '123-456-7890', 'LIB-2025-0001',
 'Staff Member', NULL, '2025-01-10 09:00:00', '2025-01-24 09:00:00', NULL,
 5000.00, 20000.00, 0.00, 25000.00, 'PENDING', '2025-01-30 10:00:00', 'Overdue by 6 days'),

-- Ticket for extended borrow
(7, 'Introduction to Algorithms - Extended', 'Introduction to Algorithms', 'Thomas H. Cormen', '978-0-26-203384-8', 'BKN-2025-0007', NULL,
 'John Doe', 'john.doe@example.com', '123-456-7890', 'LIB-2025-0001',
 'Admin User', NULL, '2025-01-08 10:00:00', '2025-01-22 10:00:00', NULL,
 10000.00, 0.00, 0.00, 10000.00, 'OPEN', '2025-01-08 10:00:00', 'Extended twice'),

-- Ticket for active borrow
(1, 'The Great Gatsby - Active', 'The Great Gatsby', 'F. Scott Fitzgerald', '978-0-7432-7356-5', 'BKN-2025-0001', NULL,
 'John Doe', 'john.doe@example.com', '123-456-7890', 'LIB-2025-0001',
 'Staff Member', NULL, '2025-01-20 10:00:00', '2025-02-03 10:00:00', NULL,
 5000.00, 0.00, 0.00, 5000.00, 'OPEN', '2025-01-20 10:00:00', 'Active borrow'),

-- Ticket for renewed borrow
(2, 'To Kill a Mockingbird - Renewed', 'To Kill a Mockingbird', 'Harper Lee', '978-0-06-112008-4', 'BKN-2025-0002', NULL,
 'Jane Smith', 'jane.smith@example.com', '098-765-4321', 'LIB-2025-0002',
 'Librarian', NULL, '2025-01-22 14:00:00', '2025-02-05 14:00:00', NULL,
 5000.00, 0.00, 0.00, 5000.00, 'OPEN', '2025-01-22 14:00:00', 'Renewed once');

-- Verify data
SELECT * FROM tickets;
