-- Create join table for book thumbnails
CREATE TABLE IF NOT EXISTS book_thumbnails (
    book_id BIGINT NOT NULL,
    file_resource_id BIGINT NOT NULL,
    PRIMARY KEY (book_id, file_resource_id),
    FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE,
    FOREIGN KEY (file_resource_id) REFERENCES file_resources(id) ON DELETE CASCADE
);

-- Create index for faster lookups
CREATE INDEX IF NOT EXISTS idx_book_thumbnails_book_id ON book_thumbnails(book_id);
CREATE INDEX IF NOT EXISTS idx_book_thumbnails_file_id ON book_thumbnails(file_resource_id);
