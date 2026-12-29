# BazaarTable — Full-Stack Restaurant Ordering & Kitchen OS

A modern, responsive full-stack restaurant web application with live order tracking, dynamic UPI QR payments, table reservations, role-based dashboards (**Customer, Admin, Staff, Kitchen**), and automated inactive-customer email re-engagement.

## Tech Stack
- **Frontend:** HTML5, CSS3, Vanilla JavaScript
- **Backend:** Java 17, Spring Boot, Spring Data JPA, Spring Web, Spring Mail
- **Database:** MySQL 8+

## Quick Start
1. Run database/schema.sql in MySQL Workbench.
2. Copy backend/src/main/resources/application.properties.example to application.properties and add your MySQL & Gmail App Password.
3. Run the server: cd backend && ./mvnw spring-boot:run
4. Open http://localhost:8080/index.html
