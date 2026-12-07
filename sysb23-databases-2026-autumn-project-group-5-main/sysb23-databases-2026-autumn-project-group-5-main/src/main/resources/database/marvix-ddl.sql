-- Drop tables if they exist (uncomment to drop)
/*DROP TABLE IF EXISTS OrderLine;
DROP TABLE IF EXISTS CustomerOrder;
DROP TABLE IF EXISTS Product;
DROP TABLE IF EXISTS Customer;
DROP TABLE IF EXISTS LoyaltyLevel;*/


CREATE TABLE LoyaltyLevel (
    LoyaltyLevelNo     CHAR (11)      NOT NULL,
    LevelName          NVARCHAR (100) NOT NULL,
    DiscountPercentage DECIMAL (5, 2) NOT NULL,
    CONSTRAINT PK_LoyaltyLevel_LoyaltyLevelNo PRIMARY KEY (LoyaltyLevelNo),
    CONSTRAINT UQ_LoyaltyLevel_LevelName UNIQUE (LevelName),
    CONSTRAINT CK_LoyaltyLevel_DiscountPercentage CHECK (DiscountPercentage BETWEEN 0 AND 100)
);

CREATE TABLE Customer (
    CustomerID      INT IDENTITY (1, 1),
    CustomerNo      CHAR (11)      NOT NULL,
    CustomerAddress NVARCHAR (255) NOT NULL,
    CustomerName    NVARCHAR (150) NOT NULL,
    LoyaltyLevelNo  CHAR (11)      NOT NULL,
    CONSTRAINT PK_Customer_CustomerID PRIMARY KEY (CustomerID),
    CONSTRAINT UQ_Customer_CustomerNo UNIQUE (CustomerNo),
    CONSTRAINT FK_Customer_LoyaltyLevel_LoyaltyLevelNo FOREIGN KEY (LoyaltyLevelNo) REFERENCES LoyaltyLevel (LoyaltyLevelNo)
);

-- DiscountPercentage is a copy of the customer's loyalty discount at the time the order
-- was placed, so old orders keep their discount if the customer's level changes later
-- (the same idea as OrderLine.UnitPrice keeping the price at the time of ordering).
CREATE TABLE CustomerOrder (
    OrderID            INT IDENTITY (1, 1),
    OrderNo            CHAR (11)      NOT NULL,
    OrderDate          DATE           NOT NULL
        CONSTRAINT DF_CustomerOrder_OrderDate DEFAULT CAST (GETDATE() AS DATE),
    CustomerID         INT            NOT NULL,
    DiscountPercentage DECIMAL (5, 2) NOT NULL
        CONSTRAINT DF_CustomerOrder_DiscountPercentage DEFAULT 0,
    CONSTRAINT PK_CustomerOrder_OrderID PRIMARY KEY (OrderID),
    CONSTRAINT UQ_CustomerOrder_OrderNo UNIQUE (OrderNo),
    CONSTRAINT FK_CustomerOrder_Customer_CustomerID FOREIGN KEY (CustomerID) REFERENCES Customer (CustomerID),
    CONSTRAINT CK_CustomerOrder_DiscountPercentage CHECK (DiscountPercentage BETWEEN 0 AND 100)
);

CREATE TABLE Product (
    ProductID    INT IDENTITY (1, 1),
    ProductNo    CHAR (11)       NOT NULL,
    ProductName  NVARCHAR (150)  NOT NULL,
    ProductPrice DECIMAL (10, 2) NOT NULL,
    CONSTRAINT PK_Product_ProductID PRIMARY KEY (ProductID),
    CONSTRAINT UQ_Product_ProductNo UNIQUE (ProductNo),
    CONSTRAINT CK_Product_Price CHECK (ProductPrice >= 0)
);

CREATE TABLE OrderLine (
    OrderID    INT             NOT NULL,
    LineNumber INT             NOT NULL,
    Quantity   INT             NOT NULL,
    UnitPrice  DECIMAL (10, 2) NOT NULL,
    ProductID  INT             NOT NULL,
    CONSTRAINT PK_OrderLine PRIMARY KEY (OrderID, LineNumber),
    CONSTRAINT FK_OrderLine_CustomerOrder_OrderID FOREIGN KEY (OrderID) REFERENCES CustomerOrder (OrderID),
    CONSTRAINT FK_OrderLine_Product_ProductID FOREIGN KEY (ProductID) REFERENCES Product (ProductID),
    CONSTRAINT CK_OrderLine_Quantity CHECK (Quantity BETWEEN 1 AND 100),
    CONSTRAINT CK_OrderLine_UnitPrice CHECK (UnitPrice >= 0)
);


-- Insert data
INSERT INTO LoyaltyLevel (LoyaltyLevelNo, LevelName, DiscountPercentage)
VALUES
    ('LL001', 'Standard', 0.00),
    ('LL002', 'Gold', 10.00);

INSERT INTO Customer (CustomerNo, CustomerAddress, CustomerName, LoyaltyLevelNo)
VALUES
    ('CUST001', 'Storgatan 1, Stockholm', 'Alice Andersson', 'LL001'),
    ('CUST002', 'Parkvägen 12, Göteborg', 'Bo Berg', 'LL002'),
    ('CUST003', 'Ängsgatan 8, Malmö', 'Clara Carlsson', 'LL002'),
    ('CUST004', 'Kyrkvägen 4, Uppsala', 'David Dahl', 'LL001'),
    ('CUST005', 'Hamnvägen 20, Lund', 'Elin Ek', 'LL002'),
    ('CUST006', 'Björkvägen 6, Västerås', 'Filip Falk', 'LL001'),
    ('CUST007', 'Skogsgatan 15, Örebro', 'Greta Gustafsson', 'LL002'),
    ('CUST008', 'Kustvägen 3, Helsingborg', 'Hugo Holm', 'LL001');

INSERT INTO Product (ProductNo, ProductName, ProductPrice)
VALUES
    ('PROD001', 'Laptop', 12999.00),
    ('PROD002', 'Desktop Computer', 9999.00),
    ('PROD003', 'Monitor 27-inch', 3499.00),
    ('PROD004', 'Mechanical Keyboard', 1299.00),
    ('PROD005', 'Wireless Mouse', 499.00),
    ('PROD006', 'USB-C Docking Station', 1999.00),
    ('PROD007', 'Computer Headset', 899.00),
    ('PROD008', 'External SSD 1TB', 1499.00);

-- Each order gets the discount of the customer's loyalty level when the order was placed:
-- Standard (LL001) = 0.00, Gold (LL002) = 10.00
INSERT INTO CustomerOrder (OrderNo, OrderDate, CustomerID, DiscountPercentage)
VALUES
    ('ORD001', '2024-01-15', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST001'), 0.00),
    ('ORD002', '2024-01-16', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST002'), 10.00),
    ('ORD003', '2024-01-17', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST003'), 10.00),
    ('ORD004', '2024-01-18', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST004'), 0.00),
    ('ORD005', '2024-01-19', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST005'), 10.00),
    ('ORD006', '2024-01-20', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST006'), 0.00),
    ('ORD007', '2024-01-21', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST007'), 10.00),
    ('ORD008', '2024-01-22', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST008'), 0.00),
    ('ORD009', '2024-02-01', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST001'), 0.00),
    ('ORD010', '2024-02-02', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST002'), 10.00),
    ('ORD011', '2024-02-03', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST003'), 10.00),
    ('ORD012', '2024-02-04', (SELECT CustomerID FROM Customer WHERE CustomerNo = 'CUST005'), 10.00);

INSERT INTO OrderLine (OrderID, LineNumber, Quantity, UnitPrice, ProductID)
VALUES
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD001'), 1, 1, 12999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD001')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD001'), 2, 1, 499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD005')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD002'), 1, 1, 9999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD002')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD002'), 2, 1, 3499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD003')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD003'), 1, 2, 1299.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD004')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD004'), 1, 1, 1999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD006')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD005'), 1, 1, 899.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD007')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD005'), 2, 1, 1499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD008')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD006'), 1, 1, 3499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD003')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD007'), 1, 1, 12999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD001')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD007'), 2, 1, 899.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD007')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD008'), 1, 2, 499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD005')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD001'), 3, 2, 1299.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD004')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD001'), 4, 1, 1999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD006')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD001'), 5, 1, 899.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD007')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD003'), 2, 1, 1499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD008')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD003'), 3, 5, 499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD005')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD003'), 4, 1, 899.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD007')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD003'), 5, 1, 1999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD006')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD007'), 3, 1, 3499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD003')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD007'), 4, 2, 499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD005')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD007'), 5, 1, 1499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD008')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD009'), 1, 1, 12999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD001')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD009'), 2, 3, 499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD005')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD010'), 1, 1, 3499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD003')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD010'), 2, 2, 899.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD007')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD011'), 1, 1, 9999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD002')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD011'), 2, 8, 499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD005')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD012'), 1, 1, 1999.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD006')),
    ((SELECT OrderID FROM CustomerOrder WHERE OrderNo = 'ORD012'), 2, 2, 1499.00, (SELECT ProductID FROM Product WHERE ProductNo = 'PROD008'));