package com.example.appfiendsfind;

public class User {
    private String nickname;
    // vvvvvvvvvvvvvv จุดแก้ไขที่ 1 vvvvvvvvvvvvvv
    private String imageUri; // เปลี่ยนจาก imageUrl
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
    private String age;
    private String status;
    private String major;
    private String occupation;
    private String gender;
    private String uid;
    private String email;
    private String username;

    public User() {
    }

    // --- Getter methods ---
    public String getNickname() {
        return nickname;
    }

    // vvvvvvvvvvvvvv จุดแก้ไขที่ 2 vvvvvvvvvvvvvv
    public String getImageUri() { // เปลี่ยนจาก getImageUrl
        return imageUri;
    }
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

    public String getAge() {
        return age;
    }

    public String getStatus() {
        return status;
    }

    public String getMajor() {
        return major;
    }

    public String getOccupation() {
        return occupation;
    }

    public String getGender() {
        return gender;
    }

    public String getUid() {
        return uid;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }

    // --- Setter methods ---
    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    // vvvvvvvvvvvvvv จุดแก้ไขที่ 3 vvvvvvvvvvvvvv
    public void setImageUri(String imageUri) { // เปลี่ยนจาก setImageUrl
        this.imageUri = imageUri;
    }
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

    public void setAge(String age) {
        this.age = age;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
