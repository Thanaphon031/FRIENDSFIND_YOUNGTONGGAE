package com.example.appfiendsfind;

import android.app.Application;
import com.cloudinary.android.MediaManager; // <-- Import ตัวนี้
import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // สร้าง Map สำหรับเก็บข้อมูลการตั้งค่า Cloudinary ของคุณ
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "dnzvpzilv");
        //config.put("api_key", "462284181612454");
        //config.put("api_secret", "OxVgtkKN6bmDCJOE9nGrerrUPiY");

        // ตั้งค่าเริ่มต้นให้กับ MediaManager ของ Cloudinary
        // ทำแค่ครั้งเดียวตอนแอปเปิด
        MediaManager.init(this, config);
    }
}
    