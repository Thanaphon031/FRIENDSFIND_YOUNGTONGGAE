package com.example.appfiendsfind;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.appfiendsfind.databinding.ActivityChooseBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ChooseActivity extends AppCompatActivity {

    private ActivityChooseBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference userRef; // ประกาศ userRef ไว้ที่นี่เพื่อใช้ร่วมกัน

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChooseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            goToLoginActivity();
            return;
        }

        // กำหนด userRef ที่นี่ครั้งเดียว
        userRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());

        setupClickListeners();
        binding.btnActivities.setSelected(true);
    }

    // vvvvvvvvvvvvvvvv [ หัวใจของการแก้ไขอยู่ตรงนี้ ] vvvvvvvvvvvvvvvv
    @Override
    protected void onResume() {
        super.onResume();
        // สั่งให้โหลดข้อมูลโปรไฟล์ทุกครั้งที่หน้านี้กลับมาแสดงผล
        loadUserProfile();
    }
    // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

    private void loadUserProfile() {
        // ใช้ addListenerForSingleValueEvent เพื่อให้มั่นใจว่าโหลดข้อมูลแค่ครั้งเดียวต่อการเรียก
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    User user = dataSnapshot.getValue(User.class);
                    if (user == null) return;

                    // อัปเดต UI ด้วยข้อมูลล่าสุด
                    binding.tvNickname.setText(user.getNickname());

                    // ตรวจสอบข้อมูลอายุก่อนแสดงผล
                    if (user.getAge() != null && !user.getAge().isEmpty()) {
                        binding.tvAge.setText("อายุ: " + user.getAge());
                    } else {
                        binding.tvAge.setText("อายุ: ไม่ระบุ");
                    }

                    // แสดงสถานะและสาขา/อาชีพ
                    String statusText;
                    if ("Student".equals(user.getStatus())) {
                        statusText = "สถานะ: " + user.getMajor();
                    } else if ("General Public".equals(user.getStatus())) {
                        statusText = "สถานะ: " + user.getOccupation();
                    } else {
                        statusText = "สถานะ: ไม่ระบุ";
                    }
                    binding.tvMajorOccupation.setText(statusText);

                    // โหลดรูปโปรไฟล์
                    Glide.with(ChooseActivity.this)
                            .load(user.getImageUri())
                            .circleCrop()
                            .placeholder(R.drawable.baseline_account_circle_24)
                            .error(R.drawable.baseline_account_circle_24)
                            .into(binding.imgProfile);
                } else {
                    Toast.makeText(ChooseActivity.this, "ไม่พบข้อมูลโปรไฟล์", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(ChooseActivity.this, "ไม่สามารถโหลดข้อมูลโปรไฟล์ได้: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupClickListeners() {
        // ปุ่ม Bottom bar
        binding.btnHome.setOnClickListener(v -> finish());
        binding.btnActivities.setOnClickListener(v -> {});
        binding.btnProfile.setOnClickListener(v -> {
            startActivity(new Intent(ChooseActivity.this, EditProfileActivity.class));
        });

        // การ์ดสนามกีฬา
        binding.cardStadium1.setOnClickListener(v -> startActivity(new Intent(ChooseActivity.this, StadiumActivity1.class)));
        binding.cardStadium2.setOnClickListener(v -> startActivity(new Intent(ChooseActivity.this, StadiumActivity2.class)));
        binding.cardStadiumBlack.setOnClickListener(v -> startActivity(new Intent(ChooseActivity.this, StadiumActivityBlack.class)));
        binding.cardStadiumSun.setOnClickListener(v -> startActivity(new Intent(ChooseActivity.this, StadiumActivitySun.class)));
    }

    private void goToLoginActivity() {
        Toast.makeText(this, "เซสชันหมดอายุ กรุณาเข้าสู่ระบบอีกครั้ง", Toast.LENGTH_LONG).show();
        Intent intent = new Intent(ChooseActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
