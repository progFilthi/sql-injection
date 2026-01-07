# SQL Injection Test Lab

A simple setup to learn and test SQL injection vulnerabilities.

## Files

- `index.html` - Frontend login form
- `LoginServer.java` - Vulnerable Java backend

## Setup

### 1. Download SQLite JDBC Driver

```bash
curl -O https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.44.1.0/sqlite-jdbc-3.36.0.3.jar
```

### 2. Compile & Run the Server

```bash
javac LoginServer.java
java -cp .:sqlite-jdbc-3.36.0.3.jar LoginServer
```

### 3. Open the Frontend

Open `index.html` in your browser.

## Test Users

| Username | Password |
|----------|----------|
| admin    | admin123 |
| user     | password |

## SQL Injection Examples

Try these in the username field:

| Input | Effect |
|-------|--------|
| `' OR '1'='1` | Bypasses login |
| `admin'--` | Login as admin without password |
| `' OR 1=1--` | Returns all users |

## ⚠️ Warning

This code is intentionally vulnerable for educational purposes. **Never use this pattern in production!**

The secure fix is to use **prepared statements**:

```java
// VULNERABLE (don't do this!)
String sql = "SELECT * FROM users WHERE username = '" + username + "'";

// SECURE (do this instead!)
PreparedStatement stmt = conn.prepareStatement("SELECT * FROM users WHERE username = ?");
stmt.setString(1, username);
```
