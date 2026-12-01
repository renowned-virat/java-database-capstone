# Schema Design

This document outlines the database schema design for the application, including the key entities, their attributes, and relationships.

---

## Entities and Relationships

### 1. **Doctor**
- **Table Name:** `doctor`
- **Attributes:**
  - `id` (Primary Key, Auto-Increment)
  - `name` (String, Not Null, Min: 3, Max: 100)
  - `specialty` (String, Not Null, Min: 3, Max: 50)
  - `email` (String, Not Null, Unique, Valid Email)
  - `password` (String, Not Null, Min: 6, Write-Only)
  - `phone` (String, Not Null, 10 Digits)
  - `available_times` (List of Strings)
- **Relationships:**
  - One-to-Many with `Appointment` (A doctor can have multiple appointments).

---

### 2. **Patient**
- **Table Name:** `patient`
- **Attributes:**
  - `id` (Primary Key, Auto-Increment)
  - `name` (String, Not Null, Min: 3, Max: 100)
  - `email` (String, Not Null, Unique, Valid Email)
  - `password` (String, Not Null, Min: 6, Write-Only)
  - `phone` (String, Not Null, 10 Digits)
  - `address` (String, Not Null, Max: 255)
- **Relationships:**
  - One-to-Many with `Appointment` (A patient can have multiple appointments).

---

### 3. **Appointment**
- **Table Name:** `appointment`
- **Attributes:**
  - `id` (Primary Key, Auto-Increment)
  - `doctor_id` (Foreign Key, References `doctor.id`)
  - `patient_id` (Foreign Key, References `patient.id`)
  - `appointment_time` (DateTime, Not Null, Future Date)
  - `status` (Integer, Default: 0)
- **Relationships:**
  - Many-to-One with `Doctor` (Each appointment is associated with one doctor).
  - Many-to-One with `Patient` (Each appointment is associated with one patient).

---

### 4. **Admin**
- **Table Name:** `admin`
- **Attributes:**
  - `id` (Primary Key, Auto-Increment)
  - `username` (String, Not Null, Unique)
  - `password` (String, Not Null, Write-Only)

---

## Notes
- **Validation:** All entities include validation constraints to ensure data integrity.
- **Token Management:** Tokens are generated and validated using the `TokenService` for authentication and authorization.
- **Relationships:** Relationships are implemented using JPA annotations like `@ManyToOne` and `@OneToMany`.

---
