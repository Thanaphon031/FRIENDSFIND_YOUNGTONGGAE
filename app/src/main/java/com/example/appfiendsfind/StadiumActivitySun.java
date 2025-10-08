package com.example.appfiendsfind;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

// 1. Import ViewBinding
import com.example.appfiendsfind.databinding.ActivityStadiumSunBinding;

// 2. Import Firebase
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

public class StadiumActivitySun extends AppCompatActivity {

    // 3. เปลี่ยนไปใช้ ViewBinding
    private ActivityStadiumSunBinding binding;

    // 4. เพิ่ม Firebase Auth และ Database
    private FirebaseAuth mAuth;
    private DatabaseReference rootRef;

    private String selectedActivity = null;
    private int selectedActivityCardId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 5. ตั้งค่า ViewBinding
        binding = ActivityStadiumSunBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 6. Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        rootRef = FirebaseDatabase.getInstance().getReference();

        // ตรวจสอบว่า Login หรือยัง
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "กรุณาเข้าสู่ระบบก่อน", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // ไม่ต้องใช้ initializeViews() แล้ว เพราะ ViewBinding จัดการให้
        setupListeners();
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.inputDate.setOnClickListener(v -> showDatePickerDialog());
        binding.inputTime.setOnClickListener(v -> showTimePickerDialog());

        binding.cardVolleyball.setOnClickListener(this::handleActivitySelection);
        binding.cardBasketball.setOnClickListener(this::handleActivitySelection);
        binding.cardBadminton.setOnClickListener(this::handleActivitySelection);
        binding.cardRunning.setOnClickListener(this::handleActivitySelection);

        // 7. เปลี่ยนปุ่ม Action ให้เรียกฟังก์ชันเข้าร่วมกิจกรรม
        binding.btnAction.setOnClickListener(v -> confirmAndJoinActivity());
    }

    // 8. เพิ่มฟังก์ชันการยืนยันและเข้าร่วมกิจกรรม
    private void confirmAndJoinActivity() {
        String date = binding.inputDate.getText().toString();
        String time = binding.inputTime.getText().toString();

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
        // --- กำหนดข้อมูลของสนามนี้ ---
        final String stadiumName = "สนามกีฬาอเนกประสงค์กลางแจ้ง";
        final String stadiumImageName = "stadiumsun"; // หรือชื่อรูปภาพที่คุณใช้
        // ---------------------------

        String activityGroupId = stadiumName.replace(" ", "_") +
                "_" + selectedActivity.replace(" ", "_") +
                "_" + date.replace("/", "-");

        rootRef.child("user_activities").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.getValue(String.class) != null && !snapshot.getValue(String.class).equals(activityGroupId)) {
                    new AlertDialog.Builder(StadiumActivitySun.this)
                            .setTitle("ยืนยันการเปลี่ยนกิจกรรม")
                            .setMessage("คุณได้เข้าร่วมกิจกรรมอื่นอยู่แล้ว ต้องการออกจากกิจกรรมเดิมและเข้าร่วมกิจกรรมนี้แทนหรือไม่?")
                            .setPositiveButton("ยืนยัน", (dialog, which) -> proceedToJoinActivity(userId, activityGroupId, stadiumName, stadiumImageName, date, time, snapshot.getValue(String.class)))
                            .setNegativeButton("ยกเลิก", null)
                            .show();
                } else {
                    proceedToJoinActivity(userId, activityGroupId, stadiumName, stadiumImageName, date, time, null);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(StadiumActivitySun.this, "ไม่สามารถตรวจสอบข้อมูลได้: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // 9. เพิ่มฟังก์ชันการบันทึกข้อมูลลง Firebase
    private void proceedToJoinActivity(String userId, String newActivityGroupId, String stadiumName, String stadiumImageName, String date, String time, String oldActivityGroupId) {
        Map<String, Object> updates = new HashMap<>();

        if (oldActivityGroupId != null) {
            updates.put("/activity_groups/" + oldActivityGroupId + "/participants/" + userId, null);
        }

        updates.put("/user_activities/" + userId, newActivityGroupId);

        String groupPath = "/activity_groups/" + newActivityGroupId;
        updates.put(groupPath + "/stadiumName", stadiumName);
        updates.put(groupPath + "/activityName", selectedActivity);
        updates.put(groupPath + "/activityDate", date);
        updates.put(groupPath + "/stadiumImageName", stadiumImageName);

        String participantPath = groupPath + "/participants/" + userId;
        updates.put(participantPath + "/joinTimestamp", com.google.firebase.database.ServerValue.TIMESTAMP);
        updates.put(participantPath + "/selectedTime", time);

        rootRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "เข้าร่วมกิจกรรมสำเร็จ!", Toast.LENGTH_LONG).show();

                Intent intent = new Intent(StadiumActivitySun.this, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();

            } else {
                Toast.makeText(this, "เข้าร่วมล้มเหลว: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // --- Logic การจัดการการเลือกกิจกรรม (โค้ดเดิม) ---
    private void handleActivitySelection(View v) {
        if (selectedActivityCardId != 0 && selectedActivityCardId != v.getId()) {
            CardView prevCard = findViewById(selectedActivityCardId);
            if (prevCard != null) {
                LinearLayout prevLayout = (LinearLayout) prevCard.getChildAt(0);
                prevLayout.setBackgroundResource(R.drawable.activity_button_border);
            }
        }

        CardView selectedCard = (CardView) v;
        LinearLayout currentLayout = (LinearLayout) selectedCard.getChildAt(0);
        currentLayout.setBackgroundResource(R.drawable.activity_button_border_selected);

        selectedActivityCardId = selectedCard.getId();
        TextView tv = (TextView) currentLayout.getChildAt(1);
        selectedActivity = tv.getText().toString();
    }

    // --- ฟังก์ชันสำหรับ Date Picker (แก้ไขเล็กน้อย) ---
    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, monthOfYear, dayOfMonth) -> {
                    // แก้ไข Format ให้ตรงกับที่อื่น
                    String formattedDate = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, monthOfYear + 1, year);
                    binding.inputDate.setText(formattedDate);
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    // --- ฟังก์ชันสำหรับ Time Picker (แก้ไขเล็กน้อย) ---
    private void showTimePickerDialog() {
        final Calendar c = Calendar.getInstance();
        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    String time = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                    binding.inputTime.setText(time);
                },
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE),
                true);
        timePickerDialog.show();
    }
}
