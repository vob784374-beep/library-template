-- Add avatar_id column to users table for Cloudinary avatar
ALTER TABLE users ADD COLUMN avatar_id BIGINT;

-- Add foreign key constraint
ALTER TABLE users ADD CONSTRAINT fk_user_avatar 
    FOREIGN KEY (avatar_id) REFERENCES file_resources(id) ON DELETE SET NULL;
