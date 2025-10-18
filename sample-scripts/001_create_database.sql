-- Description: Create sample database and set context
-- This script creates a sample database for testing

-- Check if database exists, create if not
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = 'SampleDB')
BEGIN
    CREATE DATABASE SampleDB;
    PRINT 'Database SampleDB created successfully';
END
ELSE
BEGIN
    PRINT 'Database SampleDB already exists';
END
GO

USE SampleDB;
GO

PRINT 'Switched to SampleDB context';
