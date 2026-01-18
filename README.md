Library Management System Project
This project is a Java Swing application that connects to a MySQL database to manage a library.

Prerequisites
To run this project, you will need:


Java 8 (or newer): JRE to run the JAR file, or JDK to run from source code.


MySQL Server: Used to store all application data.

How to Run the Project
You can choose between a quick setup using the JAR file or a full setup using an IDE.

Option 1: The Quick Way (Runnable JAR)
This is the fastest method to view the application.

Setup the Database

Open your MySQL client (e.g., MySQL Workbench).

Execute the following commands:

SQL
CREATE DATABASE library_db;
USE library_db;

Run the provided schema.sql file to create tables and add sample data.

Run the Application


CRITICAL: The project assumes the MySQL root password is your_password.

If your password matches, double-click Library Management.jar or run it via command line:

Bash
java -jar "Library Management.jar"

If your password is different, you must use Option 2 to update the code.

Option 2: The Full Way (IDE)
Use this method to gain full control or use a custom database password.


Setup the Database: Follow the database setup steps from Option 1.


Setup the IDE: Open the project in IntelliJ, Eclipse, or another IDE and ensure the mysql-connector-j-....jar is added to the build path.


Configure Your Password: * Open src/DatabaseConnection.java.

Locate line 18: private static final String DB_PASS = "your_password";.

Replace "your_password" with your actual MySQL root password.


Run the Project: Locate and run Main.java.

Login Credentials
Use the following administrator credentials to log in:

Field	Credential
Username	
Ravi Sharma 


Password
ravi@123 


Note: Additional admin accounts can be found within the schema.sql file