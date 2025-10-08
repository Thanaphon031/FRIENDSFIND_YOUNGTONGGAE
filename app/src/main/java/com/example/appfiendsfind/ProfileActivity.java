package com.example.appfiendsfind;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.appfiendsfind.databinding.ActivityProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference usersRef;
    private ValueEventListener userProfileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            goToLoginActivity();
            return;
        }

        usersRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());

        binding.btnLogout.setOnClickListener(v -> logoutUser());
        binding.btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(ProfileActivity.this, EditProfileActivity.class))
        );
    }

    private void loadUserProfile() {
        setLoading(true);

        if (userProfileListener == null) {
            userProfileListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    // ตรวจสอบก่อนว่า Activity ยังทำงานอยู่และไม่ถูกปิดไปแล้ว
                    if (isFinishing() || isDestroyed()) {
                        return; // ถ้า Activity กำลังจะปิด, ให้หยุดทำงานทันที
                    }

                    if (snapshot.exists()) {
                        // vvvvvvvvvvvv **จุดแก้ไขที่ถูกต้อง** vvvvvvvvvvvv
                        // ใช้คลาส User ที่คุณสร้างขึ้นเอง ไม่ใช่คลาสของ Firestore
                        User user = snapshot.getValue(User.class);
                        // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

                        if (user != null) {
                            binding.tvNickname.setText(user.getNickname());
                            binding.tvAge.setText("อายุ: " + user.getAge());

                            String statusText;
                            if ("Student".equals(user.getStatus())) {
                                statusText = "สถานะ: " + user.getMajor();
                            } else if ("General Public".equals(user.getStatus())) {
                                statusText = "สถานะ: " + user.getOccupation();
                            } else {
                                statusText = "สถานะ: ไม่ระบุ";
                            }
                            binding.tvMajorOccupation.setText(statusText);

                            // การตรวจสอบอีกชั้นก่อนเรียก Glide เพื่อความปลอดภัยสูงสุด
                            if (ProfileActivity.this != null && !isFinishing()) {
                                Glide.with(ProfileActivity.this)
                                        .load(user.getImageUri()) // ดึง URL จาก Cloudinary ที่เก็บใน Realtime DB
                                        .circleCrop()
                                        .placeholder(R.drawable.baseline_account_circle_24)
                                        .into(binding.imgProfile);
                            }
                        }
                    } else {
                        Toast.makeText(ProfileActivity.this, "ไม่พบข้อมูลโปรไฟล์", Toast.LENGTH_SHORT).show();
                    }
                    setLoading(false);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    Toast.makeText(ProfileActivity.this, "ไม่สามารถโหลดข้อมูลได้: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            };
        }

        // ดึงข้อมูลแค่ครั้งเดียวเพื่อประสิทธิภาพที่ดี
        usersRef.addListenerForSingleValueEvent(userProfileListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mAuth.getCurrentUser() != null) {
            // เรียกใช้ที่นี่ที่เดียว เพื่อให้ข้อมูลอัปเดตเสมอเมื่อกลับมาที่หน้านี้
            loadUserProfile();
        }
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            binding.progressBar.setVisibility(View.VISIBLE);
            binding.contentLayout.setVisibility(View.GONE);
        } else {
            binding.progressBar.setVisibility(View.GONE);
            binding.contentLayout.setVisibility(View.VISIBLE);
        }
    }

    private void logoutUser() {
        mAuth.signOut();
        goToLoginActivity();
    }

    private void goToLoginActivity() {
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
