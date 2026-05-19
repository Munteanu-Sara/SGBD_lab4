-- Database: Spital (create with: CREATE DATABASE Spital; then run this script)
-- 1. Parent table (Spital)
CREATE TABLE IF NOT EXISTS Spital (
    cod_spital SERIAL PRIMARY KEY,
    nume_spital VARCHAR(100) NOT NULL,
    adresa VARCHAR(100)
);

-- 2. Child table (Sectii_Spital)
CREATE TABLE IF NOT EXISTS Sectii_Spital (
    cod_sectie SERIAL PRIMARY KEY,
    nume_sectie VARCHAR(100) NOT NULL,
    cod_spital INT,
    CONSTRAINT fk_spital
        FOREIGN KEY (cod_spital)
        REFERENCES Spital(cod_spital)
        ON DELETE CASCADE
);

-- 3. Sample data: Spital
INSERT INTO Spital (nume_spital, adresa) VALUES
('Spitalul Clinic de Urgență Bagdasar-Arseni', 'Bucuresti'),
('Spitalul Clinic de Urgență Sfântul Ioan', 'Bucuresti'),
('Institutul Inimii Niculae Stăncioiu', 'Cluj-Napoca'),
('Regina Maria', 'Cluj-Napoca'),
('Spitalul Județean de Urgență Sfântul Ioan cel Nou', 'Suceava')
;

-- 4. Sample data: Sectii_Spital
INSERT INTO Sectii_Spital (nume_sectie, cod_spital) VALUES
('Urgențe', 1),
('ATI', 1),
('Chirurgie', 2),
('Cardiologie', 3),
('Pediatrie', 3),
('Obstetrică și Ginecologie', 4),
('Neurologie', 5),
('Radiologie', 5)
;

-- 5. Verify with JOIN
-- SELECT s.nume_spital, sec.nume_sectie
-- FROM Spital s
-- INNER JOIN Sectii_Spital sec ON s.cod_spital = sec.cod_spital
-- ORDER BY s.nume_spital;
