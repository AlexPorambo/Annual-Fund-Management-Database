-- ============================================================
-- BETA UNIVERSITY ANNUAL FUND MANAGEMENT SYSTEM
-- Physical Database Design / Oracle SQL Schema
-- Created by: Liam Doyle and Alex Porambo
-- Course: CS-360
-- Date: 11/15/2026
-- Purpose: This project is designed to create a database for 
-- managing donor information, pledges, payments, and fundraising 
-- activities at Beta University. The system allows users to
-- store, organize, and retrieve records efficiently.
-- ============================================================

-- ============================================================
-- 1. DROP TABLES
-- ============================================================

-- Alex Porambo: dependent tables
DROP TABLE EVENT_ATTENDANCE CASCADE CONSTRAINTS;
DROP TABLE MATCHING_GIFT CASCADE CONSTRAINTS;
DROP TABLE PAYMENT CASCADE CONSTRAINTS;

-- Liam Doyle: dependent tables first, then parent tables
DROP TABLE CONTACT CASCADE CONSTRAINTS;
DROP TABLE PLEDGE CASCADE CONSTRAINTS;
DROP TABLE DONOR CASCADE CONSTRAINTS;
DROP TABLE FUNDRAISING_EVENT CASCADE CONSTRAINTS;
DROP TABLE CLASS_REPRESENTATIVE CASCADE CONSTRAINTS;
DROP TABLE PHONOTHON_VOLUNTEER CASCADE CONSTRAINTS;

-- Alex Porambo: remaining tables
DROP TABLE CORPORATION CASCADE CONSTRAINTS;
DROP TABLE DONOR_CIRCLE CASCADE CONSTRAINTS;
DROP TABLE DONOR_CATEGORY CASCADE CONSTRAINTS;

-- ============================================================
-- 2. CREATE TABLES
-- ============================================================

-- Alex Porambo: tables without foreign keys to Liam's tables

--Create the 'CORPORATION' table
CREATE TABLE CORPORATION (
    CorporationID                   NUMBER(6) NOT NULL
                                    CONSTRAINT corporation_pk PRIMARY KEY,
    CorporationName                 VARCHAR2(100) NOT NULL,    
    CorporationContactInformation   VARCHAR2(255) DEFAULT NULL,
    CorporationAddress              VARCHAR2(255) DEFAULT NULL,
    CONSTRAINT corporation_id_ck CHECK (CorporationID BETWEEN 1 AND 999999)
);

-- Create the 'DONOR_CIRCLE' table
CREATE TABLE DONOR_CIRCLE(
    DonorCircleID       NUMBER(6) NOT NULL
                        CONSTRAINT donor_circle_pk PRIMARY KEY,
    CircleName          VARCHAR2(100) NOT NULL CONSTRAINT donor_circle_name_uq UNIQUE,
    CircleMinimumAmount NUMBER(10,2) DEFAULT 0.00 NOT NULL,
    CircleMaxAmount     NUMBER(10,2) NOT NULL,
    CONSTRAINT donor_circle_id_ck CHECK (DonorCircleID BETWEEN 1 AND 999999),
    CONSTRAINT donor_circle_min_ck CHECK (CircleMinimumAmount >= 0.00),
    CONSTRAINT donor_circle_max_ck CHECK (CircleMaxAmount >= CircleMinimumAmount)
);

-- Create the 'DONOR_CATEGORY' table
CREATE TABLE DONOR_CATEGORY (
    CategoryID   NUMBER(6) NOT NULL
                 CONSTRAINT donor_category_pk PRIMARY KEY,
    CategoryName VARCHAR2(100) NOT NULL CONSTRAINT donor_category_name_uq UNIQUE,
    CONSTRAINT donor_category_id_ck CHECK (CategoryID BETWEEN 1 AND 999999)
);

-- Liam Doyle: first-half tables from the physical design spreadsheet.

-- Create the 'PHONOTHON_VOLUNTEER' table
CREATE TABLE PHONOTHON_VOLUNTEER (
    VolunteerID                  NUMBER(6) NOT NULL
                                 CONSTRAINT phonothon_volunteer_pk PRIMARY KEY,
    VolunteerName                VARCHAR2(100) DEFAULT 'Jane Doe' NOT NULL,
    VolunteerContactInformation  VARCHAR2(255) DEFAULT NULL,
    CONSTRAINT phonothon_volunteer_id_ck CHECK (VolunteerID BETWEEN 1 AND 999999)
);

-- Create the 'CLASS_REPRESENTATIVE' table
CREATE TABLE CLASS_REPRESENTATIVE (
    RepresentativeID             NUMBER(6) NOT NULL
                                 CONSTRAINT class_representative_pk PRIMARY KEY,
    RepresentativeName           VARCHAR2(100) DEFAULT 'Jane Doe' NOT NULL,
    RepGraduationYear            DATE DEFAULT DATE '1940-01-01' NOT NULL,
    RepContactInformation        VARCHAR2(255) DEFAULT NULL,
    CONSTRAINT class_representative_id_ck CHECK (RepresentativeID BETWEEN 1 AND 999999)
);

-- Create the 'FUNDRAISING_EVENT' table
CREATE TABLE FUNDRAISING_EVENT (
    EventID         NUMBER(6) NOT NULL
                    CONSTRAINT fundraising_event_pk PRIMARY KEY,
    EventName       VARCHAR2(100) NOT NULL,
    EventDate       DATE NOT NULL,
    EventLocation   VARCHAR2(255) NOT NULL,
    CONSTRAINT fundraising_event_id_ck CHECK (EventID BETWEEN 1 AND 999999)
);

-- Create the 'DONOR' table
CREATE TABLE DONOR (
    DonorID              NUMBER(6) NOT NULL
                         CONSTRAINT donor_pk PRIMARY KEY,
    DonorName            VARCHAR2(100) NOT NULL,
    DonorAddress         VARCHAR2(255) DEFAULT NULL,
    DonorPhoneNumber     VARCHAR2(20) DEFAULT NULL,
    DonorGraduationYear  NUMBER(4) DEFAULT NULL,
    DonorCircleID        NUMBER(6) DEFAULT NULL,
    CONSTRAINT donor_id_ck CHECK (DonorID BETWEEN 1 AND 999999),
    CONSTRAINT donor_graduation_year_ck CHECK (DonorGraduationYear BETWEEN 1900 AND 2100),
    CONSTRAINT donor_circle_ref_ck CHECK (DonorCircleID BETWEEN 1 AND 999999),
    CONSTRAINT donor_circle_fk FOREIGN KEY (DonorCircleID)
        REFERENCES DONOR_CIRCLE(DonorCircleID)
);

-- Create the 'PLEDGE' table
CREATE TABLE PLEDGE (
    PledgeID             NUMBER(6) NOT NULL
                         CONSTRAINT pledge_pk PRIMARY KEY,
    DonorID              NUMBER(6) NOT NULL,
    PledgeDate           DATE NOT NULL,
    AmountPledged        NUMBER(10,2) DEFAULT 0.00 NOT NULL,
    PledgePaymentMethod  VARCHAR2(50) NOT NULL,
    NumOfPayments        NUMBER(3) DEFAULT 1 NOT NULL,
    PledgeFiscalYear     NUMBER(4) NOT NULL,
    CONSTRAINT pledge_id_ck CHECK (PledgeID BETWEEN 1 AND 999999),
    CONSTRAINT pledge_donor_id_ck CHECK (DonorID BETWEEN 1 AND 999999),
    CONSTRAINT pledge_amount_ck CHECK (AmountPledged >= 0.00),
    CONSTRAINT pledge_num_payments_ck CHECK (NumOfPayments BETWEEN 1 AND 999),
    CONSTRAINT pledge_fiscal_year_ck CHECK (PledgeFiscalYear BETWEEN 1900 AND 2100),
    CONSTRAINT pledge_donor_fk FOREIGN KEY (DonorID)
        REFERENCES DONOR(DonorID)
);

-- Create the 'CONTACT' table
CREATE TABLE CONTACT (
    ContactID        NUMBER(6) NOT NULL
                     CONSTRAINT contact_pk PRIMARY KEY,
    DonorID          NUMBER(6) NOT NULL,
    Contact_Date     DATE NOT NULL,
    Contact_Method   VARCHAR2(50) NOT NULL,
    Contact_Outcome  VARCHAR2(255) DEFAULT NULL,
    CONSTRAINT contact_id_ck CHECK (ContactID BETWEEN 1 AND 999999),
    CONSTRAINT contact_donor_id_ck CHECK (DonorID BETWEEN 1 AND 999999),
    CONSTRAINT contact_donor_fk FOREIGN KEY (DonorID)
        REFERENCES DONOR(DonorID)
);


-- Alex Porambo: tables that depend on Liam's tables

-- Create the 'PAYMENT' table
CREATE TABLE PAYMENT (
    PaymentID       NUMBER(6) NOT NULL
                    CONSTRAINT payment_pk PRIMARY KEY,
    PledgeID        NUMBER(6) NOT NULL,
    PaymentAmount   NUMBER(10,2) DEFAULT 0.00 NOT NULL,
    PaymentDue      NUMBER(10,2) DEFAULT 0.00 NOT NULL,
    PaymentDueDate  DATE DEFAULT NULL,
    CONSTRAINT payment_id_ck CHECK (PaymentID BETWEEN 1 AND 999999),
    CONSTRAINT payment_pledge_id_ck CHECK (PledgeID BETWEEN 1 AND 999999),
    CONSTRAINT payment_amount_ck CHECK (PaymentAmount >= 0.00),
    CONSTRAINT payment_due_ck CHECK (PaymentDue >= 0.00)
);

-- Create the 'MATCHING_GIFT' table
CREATE TABLE MATCHING_GIFT (
    MatchingGiftID     NUMBER(6) NOT NULL
                       CONSTRAINT matching_gift_pk PRIMARY KEY,
    PledgeID           NUMBER(6) NOT NULL CONSTRAINT matching_gift_pledge_uq UNIQUE,
    CorporationID      NUMBER(6) NOT NULL,
    MatchingAmount     NUMBER(10,2) DEFAULT 0.00 NOT NULL,
    MatchingPaymentDate DATE DEFAULT NULL,
    CONSTRAINT matching_gift_id_ck CHECK (MatchingGiftID BETWEEN 1 AND 999999),
    CONSTRAINT matching_gift_pledge_id_ck CHECK (PledgeID BETWEEN 1 AND 999999),
    CONSTRAINT matching_gift_corp_id_ck CHECK (CorporationID BETWEEN 1 AND 999999),
    CONSTRAINT matching_gift_amount_ck CHECK (MatchingAmount >= 0.00),
    CONSTRAINT matching_gift_corp_fk FOREIGN KEY (CorporationID)
        REFERENCES CORPORATION(CorporationID)
);
    
-- Create the 'EVENT_ATTENDANCE' associative table
-- EventID and DonorID together form the primary key.
CREATE TABLE EVENT_ATTENDANCE (
    EventID            NUMBER(6) NOT NULL,
    DonorID            NUMBER(6) NOT NULL,
    CONSTRAINT event_attendance_pk PRIMARY KEY (EventID, DonorID),
    CONSTRAINT event_attendance_event_ck CHECK (EventID BETWEEN 1 AND 999999),
    CONSTRAINT event_attendance_donor_ck CHECK (DonorID BETWEEN 1 AND 999999)
);
    
-- Liam: Complete the foreign keys for Alex's associative/dependent tables.
-- These connections are marked as foreign keys in the spreadsheet.
ALTER TABLE PAYMENT
    ADD CONSTRAINT payment_pledge_fk FOREIGN KEY (PledgeID)
        REFERENCES PLEDGE(PledgeID);
ALTER TABLE MATCHING_GIFT
    ADD CONSTRAINT matching_gift_pledge_fk FOREIGN KEY (PledgeID)
        REFERENCES PLEDGE(PledgeID);
ALTER TABLE EVENT_ATTENDANCE
    ADD CONSTRAINT event_attendance_event_fk FOREIGN KEY (EventID)
        REFERENCES FUNDRAISING_EVENT(EventID);
ALTER TABLE EVENT_ATTENDANCE
    ADD CONSTRAINT event_attendance_donor_fk FOREIGN KEY (DonorID)
        REFERENCES DONOR(DonorID);

-- ============================================================
-- 3. INSERT DATA
-- ============================================================

-- Alex Porambo: load independent tables first

-- Load the 'CORPORATION' table (10 rows)
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (1, 'Keystone Industries', 'contact@keystone.example', '100 Main St, Allentown PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (2, 'Summit Technologies', 'office@summit.example', '200 Oak St, Bethlehem PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (3, 'Valley Manufacturing', 'info@valley.example', '300 Pine St, Easton PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (4, 'Northstar Group', 'giving@northstar.example', '400 Cedar St, Reading PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (5, 'Riverbend Logistics', 'hr@riverbend.example', '500 Market St, Lancaster PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (6, 'Liberty Solutions', 'contact@liberty.example', '600 Broad St, Philadelphia PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (7, 'Pioneer Systems', 'support@pioneer.example', '700 Walnut St, Harrisburg PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (8, 'Evergreen Services', 'office@evergreen.example', '800 Elm St, York PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (9, 'Harbor Enterprises', 'giving@harbor.example', '900 State St, Scranton PA');
INSERT INTO CORPORATION (CorporationID, CorporationName, CorporationContactInformation, CorporationAddress) VALUES (10, 'Blue Ridge Partners', 'contact@blueridge.example', '1000 Maple St, Wilkes-Barre PA');

-- Load the 'DONOR_CIRCLE' table (10 rows)
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (1, 'Bronze', 0.00, 499.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (2, 'Silver', 500.00, 999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (3, 'Gold', 1000.00, 2499.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (4, 'Platinum', 2500.00, 4999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (5, 'Diamond', 5000.00, 9999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (6, 'Leadership', 10000.00, 19999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (7, 'Benefactor', 20000.00, 49999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (8, 'Patron', 50000.00, 99999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (9, 'Founder', 100000.00, 499999.99);
INSERT INTO DONOR_CIRCLE (DonorCircleID, CircleName, CircleMinimumAmount, CircleMaxAmount) VALUES (10, 'Legacy', 500000.00, 999999.99);

-- Load the 'DONOR_CATEGORY' table (10 rows)
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (1, 'Alumni');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (2, 'Faculty');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (3, 'Staff');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (4, 'Parent');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (5, 'Student');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (6, 'Friend');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (7, 'Foundation');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (8, 'Corporate');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (9, 'Community Partner');
INSERT INTO DONOR_CATEGORY (CategoryID, CategoryName) VALUES (10, 'Other');


-- Liam Doyle: load first-half tables (parent rows before child rows)

-- Load the 'PHONOTHON_VOLUNTEER' table (10 rows)
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (1, 'Emma Carter', 'emma.carter@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (2, 'Noah Williams', 'noah.williams@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (3, 'Olivia Brown', 'olivia.brown@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (4, 'Liam Anderson', 'liam.anderson@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (5, 'Ava Martinez', 'ava.martinez@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (6, 'James Wilson', 'james.wilson@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (7, 'Sophia Davis', 'sophia.davis@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (8, 'Mason Taylor', 'mason.taylor@example.com');
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (9, 'Isabella Moore', NULL);
INSERT INTO PHONOTHON_VOLUNTEER (VolunteerID, VolunteerName, VolunteerContactInformation) VALUES (10, 'Ethan Thomas', 'ethan.thomas@example.com');

-- Load the 'CLASS_REPRESENTATIVE' table (10 rows)
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (1, 'Michael Reed', DATE '2008-05-15', 'mreed@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (2, 'Sarah Collins', DATE '2010-05-15', 'scollins@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (3, 'Daniel Price', DATE '2012-05-15', 'dprice@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (4, 'Emily Parker', DATE '2014-05-15', 'eparker@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (5, 'Joshua Allen', DATE '2016-05-15', 'jallen@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (6, 'Megan Foster', DATE '2018-05-15', 'mfoster@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (7, 'Tyler Young', DATE '2020-05-15', 'tyoung@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (8, 'Rachel Hall', DATE '2022-05-15', 'rhall@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (9, 'Brandon Scott', DATE '2024-05-15', 'bscott@example.com');
INSERT INTO CLASS_REPRESENTATIVE (RepresentativeID, RepresentativeName, RepGraduationYear, RepContactInformation) VALUES (10, 'Nicole Adams', DATE '2026-05-15', NULL);

-- Load the 'FUNDRAISING_EVENT' table (10 rows)
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (1, 'Fall Alumni Reception', DATE '2026-10-03', 'Beta University Alumni Hall');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (2, 'Annual Giving Breakfast', DATE '2026-10-10', 'Beta University Student Center');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (3, 'Homecoming Fundraiser', DATE '2026-10-17', 'Beta University Athletic Center');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (4, 'Community Giving Day', DATE '2026-10-24', 'Allentown Community Hall');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (5, 'Scholarship Dinner', DATE '2026-11-07', 'Beta University Conference Room');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (6, 'Phonothon Kickoff', DATE '2026-11-12', 'Beta University Library');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (7, 'Alumni Networking Night', DATE '2026-11-19', 'Bethlehem Civic Center');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (8, 'Winter Charity Auction', DATE '2026-12-03', 'Beta University Alumni Hall');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (9, 'Faculty and Staff Fundraiser', DATE '2026-12-10', 'Beta University Student Center');
INSERT INTO FUNDRAISING_EVENT (EventID, EventName, EventDate, EventLocation) VALUES (10, 'Year-End Donor Celebration', DATE '2026-12-17', 'Beta University Conference Room');

-- Load the 'DONOR' table (10 rows)
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (1, 'Robert Miller', '12 Main St, Allentown PA', '610-555-0101', 2006, 1);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (2, 'Jennifer Lopez', '24 Oak St, Bethlehem PA', '610-555-0102', 2008, 1);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (3, 'David Harris', '36 Pine St, Easton PA', '610-555-0103', 2010, 1);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (4, 'Ashley Turner', '48 Cedar St, Reading PA', '610-555-0104', 2012, 2);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (5, 'Christopher Lee', '60 Walnut St, Lancaster PA', '610-555-0105', 2014, 2);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (6, 'Amanda Clark', '72 Market St, Philadelphia PA', '215-555-0106', 2016, 3);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (7, 'Matthew Green', '84 Broad St, Harrisburg PA', '717-555-0107', 2018, 3);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (8, 'Lauren Baker', '96 Maple St, York PA', '717-555-0108', 2020, 3);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (9, 'Andrew Lewis', '108 Elm St, Scranton PA', '570-555-0109', 2022, 3);
INSERT INTO DONOR (DonorID, DonorName, DonorAddress, DonorPhoneNumber, DonorGraduationYear, DonorCircleID) VALUES (10, 'Grace Walker', NULL, NULL, NULL, 4);

-- Load the 'PLEDGE' table (10 rows)
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (1, 1, DATE '2026-10-04', 100.00, 'Credit Card', 1, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (2, 2, DATE '2026-10-11', 200.00, 'Check', 2, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (3, 3, DATE '2026-10-18', 200.00, 'Cash', 1, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (4, 4, DATE '2026-10-25', 500.00, 'Credit Card', 2, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (5, 5, DATE '2026-11-01', 500.00, 'Check', 1, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (6, 6, DATE '2026-11-03', 1000.00, 'Bank Transfer', 2, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (7, 7, DATE '2026-11-05', 1000.00, 'Credit Card', 1, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (8, 8, DATE '2026-11-07', 1500.00, 'Check', 2, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (9, 9, DATE '2026-11-09', 1500.00, 'Bank Transfer', 1, 2026);
INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (10, 10, DATE '2026-11-11', 2500.00, 'Credit Card', 2, 2026);

-- Load the 'CONTACT' table (10 rows)
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (1, 1, DATE '2026-09-25', 'Phone', 'Interested in the fall reception');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (2, 2, DATE '2026-09-28', 'Email', 'Requested giving details');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (3, 3, DATE '2026-10-01', 'Phone', 'Agreed to make a pledge');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (4, 4, DATE '2026-10-05', 'Email', 'Requested a reminder');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (5, 5, DATE '2026-10-08', 'In Person', 'Discussed the scholarship fund');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (6, 6, DATE '2026-10-12', 'Phone', 'Confirmed interest in giving');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (7, 7, DATE '2026-10-15', 'Email', 'Received donation instructions');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (8, 8, DATE '2026-10-20', 'Phone', 'Will pledge after the next event');
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (9, 9, DATE '2026-10-22', 'Email', NULL);
INSERT INTO CONTACT (ContactID, DonorID, Contact_Date, Contact_Method, Contact_Outcome) VALUES (10, 10, DATE '2026-10-27', 'In Person', 'Confirmed a year-end pledge');

-- Alex Porambo: load tables referencing Liam's records

-- Load the 'PAYMENT' table (10 rows)
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (1, 1, 100.00, 0.00, DATE '2026-12-01');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (2, 2, 150.00, 50.00, DATE '2026-12-05');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (3, 3, 200.00, 0.00, DATE '2026-12-10');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (4, 4, 350.00, 150.00, DATE '2026-12-12');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (5, 5, 500.00, 0.00, DATE '2026-12-15');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (6, 6, 750.00, 250.00, DATE '2026-12-18');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (7, 7, 1000.00, 0.00, DATE '2026-12-20');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (8, 8, 1250.00, 250.00, DATE '2026-12-22');
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (9, 9, 1500.00, 0.00, NULL);
INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) VALUES (10, 10, 2000.00, 500.00, DATE '2026-12-30');

-- Load the 'MATCHING_GIFT' table (10 rows)
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (1, 1, 1, 100.00, DATE '2026-12-02');
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (2, 2, 2, 150.00, NULL);
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (3, 3, 3, 200.00, DATE '2026-12-11');
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (4, 4, 4, 350.00, NULL);
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (5, 5, 5, 500.00, DATE '2026-12-16');
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (6, 6, 6, 750.00, NULL);
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (7, 7, 7, 1000.00, DATE '2026-12-21');
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (8, 8, 8, 1250.00, NULL);
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (9, 9, 9, 1500.00, DATE '2026-12-26');
INSERT INTO MATCHING_GIFT (MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) VALUES (10, 10, 10, 2000.00, NULL);

-- Load the 'EVENT_ATTENDANCE' associative table (5 rows)
INSERT INTO EVENT_ATTENDANCE (EventID, DonorID) VALUES (1, 1);
INSERT INTO EVENT_ATTENDANCE (EventID, DonorID) VALUES (1, 2);
INSERT INTO EVENT_ATTENDANCE (EventID, DonorID) VALUES (2, 3);
INSERT INTO EVENT_ATTENDANCE (EventID, DonorID) VALUES (3, 4);
INSERT INTO EVENT_ATTENDANCE (EventID, DonorID) VALUES (4, 5);