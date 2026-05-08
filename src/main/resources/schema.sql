-- Database schema for library management system

-- Create roles table
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

-- Create users table
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    avatar_path VARCHAR(255),
    avatar_id BIGINT,
    FOREIGN KEY (avatar_id) REFERENCES file_resources(id)
);

-- Create user_roles table
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (role_id) REFERENCES roles(id)
);

-- Create categories table
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    created_at DATETIME,
    book_count INT DEFAULT 0
);

-- Create books table - Updated for library management
CREATE TABLE IF NOT EXISTS books (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255) NOT NULL,
    isbn VARCHAR(255),
    book_code VARCHAR(255),
    image_path VARCHAR(255),
    
    -- Publication info
    publisher VARCHAR(255),
    publication_year INT,
    edition INT,
    language VARCHAR(50),
    pages INT,
    description TEXT,
    
    -- Location and status
    shelf_location VARCHAR(100),
    circulation_status VARCHAR(20) DEFAULT 'AVAILABLE',
    publication_status VARCHAR(20) DEFAULT 'DRAFT',
    total_copies INT DEFAULT 1,
    available_copies INT DEFAULT 1,
    
    -- System management info
    created_at DATETIME,
    updated_at DATETIME,
    published_at DATETIME,
    created_by BIGINT,
    approved_by BIGINT
);

-- Create book_categories junction table for many-to-many relationship
CREATE TABLE IF NOT EXISTS book_categories (
    book_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    PRIMARY KEY (book_id, category_id),
    FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE,
    FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE
);

-- Create readers table - Updated for library membership management
CREATE TABLE IF NOT EXISTS readers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(255),
    user_code VARCHAR(255),
    
    -- Membership information
    membership_number VARCHAR(100),
    membership_type VARCHAR(50),  -- STUDENT, FACULTY, PUBLIC
    membership_start_date DATE,
    membership_expiry_date DATE,
    status VARCHAR(50) DEFAULT 'ACTIVE',  -- ACTIVE, INACTIVE, EXPIRED, SUSPENDED
    max_books_allowed INT DEFAULT 5,
    current_books_count INT DEFAULT 0,
    
    -- Contact and fines
    address TEXT,
    emergency_contact VARCHAR(255),
    fines DECIMAL(10,2) DEFAULT 0.0
);

-- Create borrow_records table - Updated with library business fields
CREATE TABLE IF NOT EXISTS borrow_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    book_id BIGINT,
    reader_id BIGINT,
    user_id BIGINT,
    borrow_date DATETIME,
    due_date DATETIME,  -- IMPORTANT: Due date for return
    actual_return_date DATETIME,  -- Actual return date
    
    -- Business fields
    status VARCHAR(50) DEFAULT 'BORROWED',  -- BORROWED, RETURNED, OVERDUE_RETURNED, RENEWED, LOST
    renewal_count INT DEFAULT 0,
    fine_amount DECIMAL(10,2) DEFAULT 0.0,
    
    FOREIGN KEY (book_id) REFERENCES books(id),
    FOREIGN KEY (reader_id) REFERENCES readers(id),
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Create fine_receipts table (for fines only, not general tickets)
CREATE TABLE IF NOT EXISTS fine_receipts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    borrow_record_id BIGINT,
    reader_id BIGINT,
    admin_id BIGINT,
    
    -- Fine details
    fine_amount DECIMAL(10,2) NOT NULL,
    fine_reason VARCHAR(255),  -- LATE_RETURN, DAMAGED_BOOK, LOST_BOOK, etc.
    
    -- Payment info
    payment_status VARCHAR(50) DEFAULT 'PENDING',  -- PENDING, PAID, WAIVED
    payment_date DATETIME,
    payment_method VARCHAR(50),
    
    -- Additional info
    notes TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (borrow_record_id) REFERENCES borrow_records(id),
    FOREIGN KEY (reader_id) REFERENCES readers(id),
    FOREIGN KEY (admin_id) REFERENCES users(id)
);

-- Create tickets table (for library transaction receipts)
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
    status VARCHAR(50) DEFAULT 'OPEN',  -- OPEN, PENDING, RESOLVED, CLOSED
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    -- Notes
    notes TEXT,
    
    FOREIGN KEY (borrow_record_id) REFERENCES borrow_records(id)
);

-- Create settings table for user preferences
CREATE TABLE IF NOT EXISTS settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    language VARCHAR(10) DEFAULT 'en',
    theme VARCHAR(20) DEFAULT 'light',
    email_notifications BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Create ticket_replies table for ticket replies/messages
CREATE TABLE IF NOT EXISTS ticket_replies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    author_name VARCHAR(255) NOT NULL,
    author_role VARCHAR(50) NOT NULL,
    author_avatar_path VARCHAR(500),
    created_at DATETIME NOT NULL,
    is_internal_note BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE
);

-- Create file_resources table for file management
DROP TABLE IF EXISTS file_resources;
CREATE TABLE file_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    type VARCHAR(50) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(255),
    file_size BIGINT,
    storage_path VARCHAR(255),
    external_url VARCHAR(255),
    is_local BOOLEAN NOT NULL DEFAULT TRUE,
    category VARCHAR(255),
    tags VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL,
    updated_at DATETIME,
    created_by VARCHAR(255)
);
