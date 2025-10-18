-- Description: Create database views
-- Creates useful views for reporting

USE SampleDB;
GO

-- Create view for user order summary
IF EXISTS (SELECT * FROM sys.views WHERE name = 'vw_UserOrderSummary')
BEGIN
    DROP VIEW vw_UserOrderSummary;
END
GO

CREATE VIEW vw_UserOrderSummary AS
SELECT
    u.UserID,
    u.Username,
    u.Email,
    COUNT(o.OrderID) AS TotalOrders,
    SUM(o.TotalAmount) AS TotalSpent,
    MAX(o.OrderDate) AS LastOrderDate
FROM Users u
LEFT JOIN Orders o ON u.UserID = o.UserID
GROUP BY u.UserID, u.Username, u.Email;
GO

PRINT 'View vw_UserOrderSummary created successfully';
GO

-- Create view for active orders
IF EXISTS (SELECT * FROM sys.views WHERE name = 'vw_ActiveOrders')
BEGIN
    DROP VIEW vw_ActiveOrders;
END
GO

CREATE VIEW vw_ActiveOrders AS
SELECT
    o.OrderID,
    u.Username,
    u.Email,
    o.OrderDate,
    o.TotalAmount,
    o.Status
FROM Orders o
INNER JOIN Users u ON o.UserID = u.UserID
WHERE o.Status IN ('Pending', 'Shipped');
GO

PRINT 'View vw_ActiveOrders created successfully';
GO
