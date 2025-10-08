package com.example.appfiendsfind;

public class ParticipantData {
    private String stadiumName;
    private String activityName;
    private String activityDate;
    private String selectedTime;
    private User user;
    private String stadiumImageName; // <-- [1. เพิ่ม Field ตัวนี้]

    // Constructor เปล่าๆ สำหรับ Firebase (จำเป็นมาก)
    public ParticipantData() {
    }

    // [2. แก้ไข Constructor ให้รับ stadiumImageName ด้วย]
    public ParticipantData(String stadiumName, String activityName, String activityDate, String selectedTime, User user, String stadiumImageName) {
        this.stadiumName = stadiumName;
        this.activityName = activityName;
        this.activityDate = activityDate;
        this.selectedTime = selectedTime;
        this.user = user;
        this.stadiumImageName = stadiumImageName; // <-- เพิ่มการกำหนดค่า
    }

    // --- Getters ---

    public String getStadiumName() {
        return stadiumName;
    }

    public String getActivityName() {
        return activityName;
    }

    public String getActivityDate() {
        return activityDate;
    }

    public String getSelectedTime() {
        return selectedTime;
    }

    public User getUser() {
        return user;
    }

    // vvvvvvvvvv [3. เพิ่ม Getter สำหรับ stadiumImageName] vvvvvvvvvv
    public String getStadiumImageName() {
        return stadiumImageName;
    }
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

    // --- Setters (ไม่จำเป็นต้องแก้ แต่มีไว้ก็ดี) ---
    public void setStadiumName(String stadiumName) {
        this.stadiumName = stadiumName;
    }
    // ... setters อื่นๆ ...
    public void setStadiumImageName(String stadiumImageName) {
        this.stadiumImageName = stadiumImageName;
    }
}
