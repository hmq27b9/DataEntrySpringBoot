// models/User.java
package models;

public record User(int id, String username, String email, String passwordHash) {}
