package org.project.projectstep1zanix.catalog.Hotel;

public class HotelManagerOptionDto {

    private Long id;
    private Long userId;
    private String username;
    private String email;
    private String fullName;

    public HotelManagerOptionDto() {
    }

    public HotelManagerOptionDto(Long id, Long userId, String username, String email, String fullName) {
        this.id = id;
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}
