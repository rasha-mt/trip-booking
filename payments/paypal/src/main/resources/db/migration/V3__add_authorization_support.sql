-- Add intent column to orders table to track AUTHORIZE vs CAPTURE
ALTER TABLE orders ADD COLUMN intent VARCHAR(16);

-- Add authorization tracking columns to transactions table
ALTER TABLE transactions ADD COLUMN transaction_type VARCHAR(32);
ALTER TABLE transactions ADD COLUMN paypal_authorization_id VARCHAR(64);
ALTER TABLE transactions ADD COLUMN expires_at TIMESTAMP;
