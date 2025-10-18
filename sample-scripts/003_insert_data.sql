-- Description: Insert sample data into tables
-- Populates Users and Orders tables with test data

USE SampleDB;
GO

-- Insert sample users
INSERT INTO Users (Username, Email, IsActive)
VALUES
    ('john_doe', 'john@example.com', 1),
    ('jane_smith', 'jane@example.com', 1),
    ('bob_wilson', 'bob@example.com', 1),
    ('alice_jones', 'alice@example.com', 0);

PRINT 'Inserted ' + CAST(@@ROWCOUNT AS NVARCHAR(10)) + ' users';
GO

-- Insert sample orders
INSERT INTO Orders (UserID, TotalAmount, Status)
VALUES
    (1, 99.99, 'Completed'),
    (1, 149.50, 'Pending'),
    (2, 79.99, 'Completed'),
    (3, 299.00, 'Shipped'),
    (3, 49.99, 'Completed');

PRINT 'Inserted ' + CAST(@@ROWCOUNT AS NVARCHAR(10)) + ' orders';
GO
