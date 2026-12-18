
# Study Tracker

Study Tracker is a web-based application developed to manage and organize daily learning activities in one place.

It helps students track their LeetCode practice, assignments, and study notes through a single platform.

## Technologies Used

### Backend
- Java
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate

### Frontend
- HTML
- CSS
- JavaScript

### Database
- MySQL

## Features

- User Registration and Login
- Secure Authentication using Spring Security
- Add, View, Update and Delete Study Items
- Track LeetCode Practice
- Manage Assignments
- Maintain Study Notes
- Store study records in MySQL

## Project Structure

```text
studytracker/
├── src/
│   ├── main/
│   │   ├── java/com/example/studytracker/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── services/
│   │   └── resources/
│   │       ├── static/
│   │       └── application.properties
│   └── test/
├── pom.xml
└── README.md
```

## How to Run the Project

1. Clone the repository.
2. Open the project in IntelliJ IDEA or VS Code.
3. Configure MySQL database credentials in `application.properties`.
4. Make sure MySQL is running and the required database exists.
5. Run `StudytrackerApplication.java`.
6. Open your browser and visit:

   http://localhost:8081

## Future Enhancements

- Study progress dashboard
- Daily study goals
- Learning streak tracking
- Progress analytics

## Author

Aditi Dharamkar

GitHub: https://github.com/aditi-dharamkar/StudyTracker
