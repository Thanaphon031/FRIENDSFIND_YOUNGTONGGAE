package com.example.appfiendsfind;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent; // <<< เพิ่ม import นี้
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.appfiendsfind.databinding.ActivityStadium1Binding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StadiumActivity1 extends AppCompatActivity {

    private ActivityStadium1Binding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference rootRef;
    private String selectedActivity = null;
    private int selectedActivityCardId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStadium1Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        rootRef = FirebaseDatabase.getInstance().getReference();

        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "กรุณาเข้าสู่ระบบก่อน", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setupListeners();
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.inputDate.setOnClickListener(v -> showDatePickerDialog());
        binding.inputTime.setOnClickListener(v -> showTimePickerDialog());

        // ตั้งค่า OnClickListener สำหรับการ์ดกิจกรรม
        binding.cardVolleyball.setOnClickListener(this::handleActivitySelection);
        binding.cardBasketball.setOnClickListener(this::handleActivitySelection);
        binding.cardBadminton.setOnClickListener(this::handleActivitySelection);
        binding.cardRunning.setOnClickListener(this::handleActivitySelection);

        binding.btnAction.setOnClickListener(v -> confirmAndJoinActivity());
    }

    private void confirmAndJoinActivity() {
        String date = binding.inputDate.getText().toString(); // รูปแบบ "dd/MM/yyyy"
        String time = binding.inputTime.getText().toString(); // รูปแบบ "HH:mm"

        // 1. ตรวจสอบข้อมูลว่าครบถ้วนหรือไม่
        if (selectedActivity == null || date.isEmpty() || time.isEmpty()) {
            Toast.makeText(this, "กรุณากรอกข้อมูลให้ครบถ้วน", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "เกิดข้อผิดพลาด: ไม่พบข้อมูลผู้ใช้", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        final String stadiumName = "ศูนย์กีฬาในร่ม 1";
        final String stadiumImageName = "stadium1"; // ชื่อรูปภาพสำหรับใช้ใน drawable

        // 2. สร้าง ID ของกลุ่มกิจกรรมที่ไม่ซ้ำกัน
        String activityGroupId = stadiumName.replace(" ", "_") +
                "_" + selectedActivity.replace(" ", "_") +
                "_" + date.replace("/", "-");

        // 3. ตรวจสอบว่า User เข้าร่วมกิจกรรมอื่นอยู่หรือไม่
        rootRef.child("user_activities").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.getValue(String.class) != null && !snapshot.getValue(String.class).equals(activityGroupId)) {
                    // ถ้า User เข้าร่วมกิจกรรมอื่นอยู่ ให้แสดง Dialog ยืนยัน
                    new androidx.appcompat.app.AlertDialog.Builder(StadiumActivity1.this)
                            .setTitle("ยืนยันการเปลี่ยนกิจกรรม")
                            .setMessage("คุณได้เข้าร่วมกิจกรรมอื่นอยู่แล้ว ต้องการออกจากกิจกรรมเดิมและเข้าร่วมกิจกรรมนี้แทนหรือไม่?")
                            .setPositiveButton("ยืนยัน", (dialog, which) -> proceedToJoinActivity(userId, activityGroupId, stadiumName, stadiumImageName, date, time, snapshot.getValue(String.class)))
                            .setNegativeButton("ยกเลิก", null)
                            .show();
                } else {
                    // ถ้ายังไม่ได้เข้าร่วมกิจกรรมใดๆ หรือกำลังจะเข้าร่วมกิจกรรมเดิมซ้ำ ให้ดำเนินการต่อเลย
                    proceedToJoinActivity(userId, activityGroupId, stadiumName, stadiumImageName, date, time, null);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(StadiumActivity1.this, "ไม่สามารถตรวจสอบข้อมูลได้: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void proceedToJoinActivity(String userId, String newActivityGroupId, String stadiumName, String stadiumImageName, String date, String time, String oldActivityGroupId) {
        // 4. เตรียมข้อมูลที่จะบันทึกลง Firebase
        Map<String, Object> updates = new HashMap<>();

        // ถ้ามีกลุ่มเก่าอยู่ ต้องลบ User ออกจากกลุ่มเก่านั้น
        if (oldActivityGroupId != null) {
            updates.put("/activity_groups/" + oldActivityGroupId + "/participants/" + userId, null);
        }

        // 5. อัปเดตโหนด /user_activities/{userId} ให้ชี้ไปที่ ID ของกลุ่มกิจกรรมใหม่
        updates.put("/user_activities/" + userId, newActivityGroupId);

        // 6. สร้าง/อัปเดตข้อมูลหลักของกลุ่มกิจกรรมใหม่ใน /activity_groups/{activityGroupId}
        String groupPath = "/activity_groups/" + newActivityGroupId;
        updates.put(groupPath + "/stadiumName", stadiumName);
        updates.put(groupPath + "/activityName", selectedActivity);
        updates.put(groupPath + "/activityDate", date);
        updates.put(groupPath + "/stadiumImageName", stadiumImageName);

        // 7. เพิ่ม user คนนี้เข้าไปใน participants ของกลุ่มใหม่
        String participantPath = groupPath + "/participants/" + userId;
        updates.put(participantPath + "/joinTimestamp", com.google.firebase.database.ServerValue.TIMESTAMP);
        updates.put(participantPath + "/selectedTime", time);

        // 8. บันทึกข้อมูลทั้งหมดลง Firebase พร้อมกัน
        rootRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "เข้าร่วมกิจกรรมสำเร็จ!", Toast.LENGTH_LONG).show();

                // vvvvvvvvvv [จุดแก้ไข] vvvvvvvvvv
                // สร้าง Intent เพื่อไปหน้า HomeActivity
                Intent intent = new Intent(StadiumActivity1.this, HomeActivity.class);
                // ตั้งค่า Flag เพื่อเคลียร์หน้าก่อนหน้าทั้งหมดออกจาก Stack
                // ทำให้เมื่อกด Back ที่หน้า Home จะเป็นการออกจากแอป ไม่ย้อนกลับมาหน้านี้อีก
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish(); // ปิดหน้าปัจจุบัน
                // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

            } else {
                Toast.makeText(this, "เข้าร่วมล้มเหลว: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }


    private void handleActivitySelection(View v) {
        // ยกเลิกการไฮไลท์การ์ดที่ถูกเลือกก่อนหน้า (ถ้ามี)
        if (selectedActivityCardId != 0 && selectedActivityCardId != v.getId()) {
            CardView prevCard = findViewById(selectedActivityCardId);
            if (prevCard != null) {
                LinearLayout prevLayout = (LinearLayout) prevCard.getChildAt(0);
                prevLayout.setBackgroundResource(R.drawable.activity_button_border);
            }
        }

        // ไฮไลท์การ์ดที่ถูกเลือกปัจจุบัน
        CardView selectedCard = (CardView) v;
        LinearLayout currentLayout = (LinearLayout) selectedCard.getChildAt(0);
        currentLayout.setBackgroundResource(R.drawable.activity_button_border_selected);

        // เก็บข้อมูลของการ์ดที่เลือก
        selectedActivityCardId = selectedCard.getId();
        TextView tv = (TextView) currentLayout.getChildAt(1);
        selectedActivity = tv.getText().toString();
    }

    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, monthOfYear, dayOfMonth) -> {
                    // ทำให้เป็นรูปแบบ dd/MM/yyyy เสมอ
                    String formattedDate = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, monthOfYear + 1, year);
                    binding.inputDate.setText(formattedDate);
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        // ไม่ให้เลือกวันในอดีต
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    private void showTimePickerDialog() {
        final Calendar c = Calendar.getInstance();
        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                    binding.inputTime.setText(time);
                },
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE),
                true); // true = 24-hour format
        timePickerDialog.show();
    }
}
