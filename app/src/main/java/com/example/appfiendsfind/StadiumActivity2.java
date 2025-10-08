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
import androidx.appcompat.app.AlertDialog; // <<< แก้ไข import ให้ถูกต้อง
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

// vvvvvvvvvv [จุดแก้ไข 1] vvvvvvvvvv
import com.example.appfiendsfind.databinding.ActivityStadium2Binding;
// ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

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

public class StadiumActivity2 extends AppCompatActivity {

    private ActivityStadium2Binding binding;

    private FirebaseAuth mAuth;
    private DatabaseReference rootRef;
    private String selectedActivity = null;
    private int selectedActivityCardId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStadium2Binding.inflate(getLayoutInflater());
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

        binding.cardVolleyball.setOnClickListener(this::handleActivitySelection);
        binding.cardBasketball.setOnClickListener(this::handleActivitySelection);
        binding.cardBadminton.setOnClickListener(this::handleActivitySelection);
        binding.cardRunning.setOnClickListener(this::handleActivitySelection);

        binding.btnAction.setOnClickListener(v -> confirmAndJoinActivity());
    }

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
        // vvvvvvvvvv [จุดแก้ไข 5] vvvvvvvvvv
        final String stadiumName = "ศูนย์กีฬาในร่ม 2";
        final String stadiumImageName = "stadium2"; // ชื่อรูปภาพสำหรับใช้ใน drawable
        // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

        String activityGroupId = stadiumName.replace(" ", "_") +
                "_" + selectedActivity.replace(" ", "_") +
                "_" + date.replace("/", "-");

        rootRef.child("user_activities").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.getValue(String.class) != null && !snapshot.getValue(String.class).equals(activityGroupId)) {
                    new AlertDialog.Builder(StadiumActivity2.this) // แก้ context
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
                Toast.makeText(StadiumActivity2.this, "ไม่สามารถตรวจสอบข้อมูลได้: " + error.getMessage(), Toast.LENGTH_SHORT).show(); // แก้ context
            }
        });
    }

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

                Intent intent = new Intent(StadiumActivity2.this, HomeActivity.class); // แก้ context
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();

            } else {
                Toast.makeText(this, "เข้าร่วมล้มเหลว: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // --- ส่วนที่เหลือไม่ต้องแก้ไข ---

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

    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, monthOfYear, dayOfMonth) -> {
                    String formattedDate = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, monthOfYear + 1, year);
                    binding.inputDate.setText(formattedDate);
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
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
                true);
        timePickerDialog.show();
    }
}
