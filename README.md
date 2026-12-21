
# Candidate Onboarding Application

## Project Overview
A five-day candidate onboarding portal that allows administrators to manage candidates and training schedules. Candidates can view their training progress.

## Technologies Used
- Frontend: Angular, TypeScript, HTML, SCSS
- Backend: Java, Spring Boot
- Database: MySQL
- API Testing: Postman

## Features
1. Admin login and candidate management.
2. Create and view candidate records.
3. Five-day training schedule.
4. Update training status.
5. Candidate dashboard.
6. Persistent storage using MySQL.

## Run the Backend
Open the backend folder and run:

    .\mvnw.cmd spring-boot:run

Backend URL: http://localhost:8080

## Run the Frontend
Open the frontend folder and run:

    npm start

Frontend URL: http://localhost:4200

## API Endpoints
- GET /api/candidates
- POST /api/candidates
- GET /api/training-schedule
- PUT /api/training-schedule/{dayNumber}
