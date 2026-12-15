-- =====================================================================
-- Cars Manager - database setup script (MS SQL Server)
-- Run this once in SSMS / Azure Data Studio / VS Code (SQL Server ext.)
-- =====================================================================

IF DB_ID(N'CarsDB') IS NULL
    CREATE DATABASE CarsDB;
GO

USE CarsDB;
GO

IF OBJECT_ID(N'dbo.cars', N'U') IS NOT NULL
    DROP TABLE dbo.cars;
GO

CREATE TABLE dbo.cars (
    id               INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    brand            NVARCHAR(50)  NOT NULL,
    model            NVARCHAR(50)  NOT NULL,
    production_year  INT           NOT NULL CHECK (production_year BETWEEN 1886 AND 2100),
    color            NVARCHAR(30)  NULL,
    fuel_type        NVARCHAR(20)  NOT NULL
                     CHECK (fuel_type IN (N'Petrol', N'Diesel', N'Hybrid', N'Electric', N'LPG')),
    mileage_km       INT           NOT NULL DEFAULT 0 CHECK (mileage_km >= 0),
    price            DECIMAL(10,2) NOT NULL CHECK (price >= 0)
);
GO

-- Sample data
INSERT INTO dbo.cars (brand, model, production_year, color, fuel_type, mileage_km, price) VALUES
(N'Toyota',        N'Corolla',  2019, N'White',  N'Hybrid',   64000, 21500.00),
(N'Volkswagen',    N'Golf',     2017, N'Grey',   N'Diesel',  128000, 14900.00),
(N'BMW',           N'320d',     2018, N'Black',  N'Diesel',   97000, 27800.00),
(N'Tesla',         N'Model 3',  2021, N'Red',    N'Electric', 41000, 38900.00),
(N'Skoda',         N'Octavia',  2016, N'Silver', N'Petrol',  152000, 11200.00),
(N'Renault',       N'Clio',     2020, N'Blue',   N'LPG',      58000, 12700.00);
GO

SELECT * FROM dbo.cars ORDER BY id;
GO
