PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS Guest (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    FullName TEXT NOT NULL,
    PassportNum TEXT NOT NULL UNIQUE,
    Email TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS GuestPhone (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    GuestID INTEGER NOT NULL,
    PhoneID TEXT NOT NULL,
    FOREIGN KEY (GuestID) REFERENCES Guest(ID) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS Hotel (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    Name TEXT NOT NULL UNIQUE,
    RoomsNum INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS RoomCategory (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    Name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS Room (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    HotelID INTEGER NOT NULL,
    RoomCategoryID INTEGER NOT NULL,
    Floor INTEGER NOT NULL,
    PricePerNight REAL NOT NULL DEFAULT 100.0,
    IsAvailable INTEGER NOT NULL DEFAULT 1,
    FOREIGN KEY (HotelID) REFERENCES Hotel(ID) ON DELETE CASCADE,
    FOREIGN KEY (RoomCategoryID) REFERENCES RoomCategory(ID)
);

CREATE TABLE IF NOT EXISTS PaymentMethod (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    Name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS BookingStatus (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    Name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS Booking (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    GuestID INTEGER NOT NULL,
    DateIn TEXT NOT NULL,
    DateOut TEXT NOT NULL,
    PaymentMethodID INTEGER NOT NULL,
    StatusID INTEGER NOT NULL,
    TotalPrice REAL NOT NULL DEFAULT 0.0,
    FOREIGN KEY (GuestID) REFERENCES Guest(ID),
    FOREIGN KEY (PaymentMethodID) REFERENCES PaymentMethod(ID),
    FOREIGN KEY (StatusID) REFERENCES BookingStatus(ID)
);

CREATE TABLE IF NOT EXISTS BookingRoom (
    BookingID INTEGER NOT NULL,
    RoomID INTEGER NOT NULL,
    PRIMARY KEY (BookingID, RoomID),
    FOREIGN KEY (BookingID) REFERENCES Booking(ID) ON DELETE CASCADE,
    FOREIGN KEY (RoomID) REFERENCES Room(ID)
);

CREATE TABLE IF NOT EXISTS Users (
    ID INTEGER PRIMARY KEY AUTOINCREMENT,
    Login TEXT NOT NULL UNIQUE,
    PasswordHash TEXT NOT NULL,
    Role TEXT NOT NULL CHECK (Role IN ('USER', 'MANAGER', 'ADMIN')),
    GuestID INTEGER,
    FOREIGN KEY (GuestID) REFERENCES Guest(ID) ON DELETE SET NULL
);

INSERT OR IGNORE INTO Hotel (ID, Name, RoomsNum) VALUES
    (1, 'Grand Plaza Hotel', 4),
    (2, 'Seaside Resort', 2);

INSERT OR IGNORE INTO RoomCategory (ID, Name) VALUES
    (1, 'Standard'),
    (2, 'Deluxe'),
    (3, 'Suite');

INSERT OR IGNORE INTO PaymentMethod (ID, Name) VALUES
    (1, 'Card'),
    (2, 'Cash'),
    (3, 'Online');

INSERT OR IGNORE INTO BookingStatus (ID, Name) VALUES
    (1, 'Pending'),
    (2, 'Paid'),
    (3, 'Confirmed'),
    (4, 'Cancelled');

INSERT OR IGNORE INTO Room (ID, HotelID, RoomCategoryID, Floor, PricePerNight, IsAvailable) VALUES
    (1, 1, 1, 2, 80.0, 1),
    (2, 1, 2, 4, 150.0, 1),
    (3, 1, 3, 6, 290.0, 1),
    (4, 1, 1, 3, 85.0, 1),
    (5, 2, 2, 2, 180.0, 1),
    (6, 2, 3, 5, 340.0, 1);

INSERT OR IGNORE INTO Guest (ID, FullName, PassportNum, Email) VALUES
    (1, 'Администратор Системы', '0000 000000', 'admin@hotel.local'),
    (2, 'Менеджер Отеля', '1111 111111', 'manager@hotel.local'),
    (3, 'Иван Иванов', '4510 123456', 'ivan@example.com');

INSERT OR IGNORE INTO GuestPhone (ID, GuestID, PhoneID) VALUES
    (1, 3, '+79991234567');
