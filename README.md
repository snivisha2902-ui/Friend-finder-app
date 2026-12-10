# Social Network Friend Finder (Java, JDBC & MySQL)

A complete full-stack **Social Network Friend Finder** web application built with **Core Java**, **Jakarta Servlets**, **JDBC**, **MySQL**, **HTML5/CSS3/JavaScript**, and **Bootstrap 5**.

---

## Project Structure

```text
social-network-friend-finder/
├── pom.xml                                  # Maven build configuration & dependencies
├── sql/
│   └── schema.sql                           # MySQL database & table creation script
├── src/
│   ├── main/
│   │   ├── java/com/friendfinder/
│   │   │   ├── model/                       # POJOs: User, FriendRequest, Friendship, FriendSuggestion, UserSearchFilter
│   │   │   ├── dao/                         # JDBC DAOs with PreparedStatements & transactions
│   │   │   ├── controller/                  # Jakarta Servlets (/api/auth/*, /api/profile, /api/users, /api/friend-requests/*, /api/friends/*, /api/dashboard, /api/avatar)
│   │   │   ├── util/                        # DBConnection, PasswordUtil (BCrypt), ValidationUtil, JsonUtil, RecommendationUtil
│   │   │   └── filter/                      # AuthFilter (session protection) & EncodingFilter (UTF-8)
│   │   ├── resources/
│   │   │   └── db.properties                # MySQL connection configuration
│   │   └── webapp/
│   │       ├── WEB-INF/web.xml              # Deployment descriptor & HttpOnly session config
│   │       ├── css/style.css                # Blue, white & purple responsive theme
│   │       ├── js/                          # Frontend API client & page modules
│   │       ├── index.html                   # Landing page
│   │       ├── login.html                   # Sign In page
│   │       ├── register.html                # Registration page
│   │       ├── dashboard.html               # User Dashboard
│   │       ├── find-friends.html            # Search, filters & friend recommendations
│   │       ├── requests.html                # Incoming & sent friend requests
│   │       ├── friends.html                 # Accepted friends list & remove friend
│   │       └── profile.html                 # View/edit profile & upload profile picture
│   └── test/java/com/friendfinder/          # JUnit 5 unit & JDBC integration tests
└── README.md
```

---

## Key Features

- **User Registration & Login**: Full validation, duplicate email/username checks, BCrypt password hashing (`jBCrypt`), and login using email or username.
- **Session Security**: `AuthFilter` protects all authenticated pages and `/api/*` endpoints, sets `no-store` cache headers, and uses `HttpOnly` session cookies.
- **User Profile**: View and update full name, age, gender, city, bio, interests, and upload/remove profile pictures (validated by magic bytes, with automatic SVG initials fallback).
- **Find Friends & Smart Recommendations**: Search by name/username, filter by city, gender, age range, and interest, and see ranked recommendations based on shared interests, city, and age proximity.
- **Friend Request & Friendship System**: Send, cancel, accept, and decline requests with duplicate prevention and atomic JDBC transactions; view and search accepted friends or remove friends.

---

## Prerequisites

1. **Java Development Kit (JDK) 17+**
2. **Apache Maven 3.9+**
3. **MySQL 8.0+** (or MariaDB 10.6+)
4. **Apache Tomcat 10.1+** (Jakarta EE 10 / `jakarta.servlet` 6.0)

---

## Step-by-Step Setup & Run Instructions

### 1. Create the MySQL Database

Log into MySQL and run the schema script:

```bash
mysql -u root -p < sql/schema.sql
```

This creates the `social_friend_finder` database and the `users`, `friend_requests`, and `friendships` tables with primary keys, foreign keys, unique constraints, and indexes.

### 2. Configure Database Credentials

Edit `src/main/resources/db.properties` and set your MySQL username and password:

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/social_friend_finder?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
db.username=root
db.password=your_mysql_password
```

Alternatively, without editing the file, you can override credentials via Tomcat JVM options (`-Ddb.url=... -Ddb.username=... -Ddb.password=...`) or environment variables (`FF_DB_URL`, `FF_DB_USER`, `FF_DB_PASSWORD`).

### 3. Build the WAR File with Maven

From the project root directory:

```bash
mvn clean package
```

This runs the JUnit 5 test suite and generates `target/friend-finder.war`.

### 4. Deploy to Apache Tomcat 10.1+

1. Copy `target/friend-finder.war` into `<TOMCAT_HOME>/webapps/`.
2. Start Apache Tomcat:
   - **Windows**: `bin\startup.bat`
   - **macOS/Linux**: `bin/startup.sh`
3. Open your browser and visit:
   - `http://localhost:8080/friend-finder/`

### 5. First-Time Usage

1. Click **Create Free Account** (`register.html`) to register your first user.
2. Register a second account (in a private/incognito window or after logging out) with overlapping interests and the same city to see **Suggested Friends**, **Find Friends**, and **Friend Requests** in action!
