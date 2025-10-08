package com.example.appfiendsfind;

import android.content.Context;
import com.cloudinary.android.MediaManager; // <--- import ตัวนี้จะใช้งานได้แล้ว
import java.util.HashMap;
import java.util.Map;

public class CloudinaryConfig {

    public static void init(Context context) {
        // ใช้ try-catch เพื่อป้องกันการ init ซ้ำซ้อน ซึ่งจะทำให้แอปแครช
        try {
            // ลองเรียกใช้ get() ถ้ามันเคยถูก init แล้ว จะไม่เกิด exception
            MediaManager.get();
        } catch (IllegalStateException e) {
            // ถ้าเกิด IllegalStateException แปลว่ายังไม่เคย init ให้เริ่มการตั้งค่า

            // ******** ใส่ข้อมูลของคุณตรงนี้ ********
            String cloudName = "dnzvpzilv";
            String apiKey = "462284181612454";
            String apiSecret = "OxVgtkKN6bmDCJOE9nGrerrUPiY"; // <--- อย่าลืมใส่ API Secret ของคุณตรงนี้!
            // ************************************

            Map<String, String> config = new HashMap<>();
            config.put("cloud_name", cloudName);
            config.put("api_key", apiKey);
            config.put("api_secret", apiSecret);

            // เริ่มต้นการใช้งาน MediaManager ด้วยข้อมูลที่เราตั้งค่า
            // นี่คือวิธีที่ถูกต้องและง่ายที่สุด
            MediaManager.init(context, config);
        }
    }
}
