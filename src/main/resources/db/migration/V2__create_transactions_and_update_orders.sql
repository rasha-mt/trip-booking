-- Alter orders table to add booking fields
ALTER TABLE orders ADD COLUMN total_amount DECIMAL(19, 2);
ALTER TABLE orders ADD COLUMN currency VARCHAR(3);
ALTER TABLE orders ADD COLUMN booking_reference VARCHAR(64);
ALTER TABLE orders ADD COLUMN created_at TIMESTAMP;

-- Create sequence for auto-incrementing transaction IDs
CREATE SEQUENCE transactions_seq
    START WITH 1
    INCREMENT BY 1;

-- Create the transactions table
CREATE TABLE transactions (
                              id INT NOT NULL,
                              order_id INT,
                              paypal_capture_id VARCHAR(64),
                              amount DECIMAL(19, 2),
                              currency VARCHAR(3),
                              status VARCHAR(32),
                              payment_method VARCHAR(32),
                              error_message VARCHAR(255),
                              created_at TIMESTAMP,
                              CONSTRAINT pk_transactions PRIMARY KEY (id),
                              CONSTRAINT fk_transactions_order FOREIGN KEY (order_id) REFERENCES orders(id)
);