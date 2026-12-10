-- Create the sequence for auto-incrementing ID
CREATE SEQUENCE orders_seq
    START WITH 1
    INCREMENT BY 1;

-- Create the orders table
CREATE TABLE orders (
                        id INT NOT NULL,
                        paypal_order_id VARCHAR(32),
                        paypal_order_status VARCHAR(32),
                        CONSTRAINT pk_orders PRIMARY KEY (id)
);