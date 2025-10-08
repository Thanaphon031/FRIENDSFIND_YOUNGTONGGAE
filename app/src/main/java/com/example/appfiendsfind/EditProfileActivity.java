package com.example.appfiendsfind;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.appfiendsfind.databinding.ActivityEditProfileBinding;

// ผมจะยึดตามโค้ดเดิมของจ่าที่ใช้ MediaManager นะครับ
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private ActivityEditProfileBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference userRef;
    private Uri selectedImageUri;
    private String currentImageUri; // ชื่อฟิลด์ใน Firebase คือ "imageUri"

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    selectedImageUri = result.getData().getData();
                    Glide.with(this)
                            .load(selectedImageUri)
                            .circleCrop()
                            .into(binding.imgProfile);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "กรุณาเข้าสู่ระบบก่อน", Toast.LENGTH_SHORT).show();
            goToLoginActivity();
            return;
        }

        userRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());

        loadCurrentProfileData();
        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.imgProfile.setOnClickListener(v -> openImagePicker());
        binding.tvChangePhoto.setOnClickListener(v -> openImagePicker());
        binding.btnSaveChanges.setOnClickListener(v -> saveProfileChanges());
        binding.btnBack.setOnClickListener(view -> finish());
        binding.btnLogout.setOnClickListener(v -> logoutUser());
    }

    private void saveProfileChanges() {
        String nickname = binding.etNickname.getText().toString().trim();
        String age = binding.etAge.getText().toString().trim();
        int selectedGenderId = binding.rgGender.getCheckedRadioButtonId();

        if (nickname.isEmpty() || age.isEmpty() || selectedGenderId == -1) {
            Toast.makeText(this, "กรุณากรอกข้อมูลให้ครบถ้วน", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        if (selectedImageUri != null) {
            // ใช้ uploadToCloudinary เดิมของจ่า
            uploadToCloudinary(selectedImageUri);
        } else {
            // ถ้าไม่มีการเลือกรูปใหม่ ให้ใช้ URL รูปเดิม (currentImageUri)
            updateProfileData(currentImageUri);
        }
    }

    // ฟังก์ชัน uploadToCloudinary เดิมของจ่า (ไม่มีการเปลี่ยนแปลง)
    private void uploadToCloudinary(Uri imageUri) {
        MediaManager.get().upload(imageUri)
                .unsigned("ml_default")
                .callback(new UploadCallback() {
                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String newImageUri = (String) resultData.get("secure_url");
                        updateProfileData(newImageUri);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Log.e("Cloudinary", "Upload error: " + error.getDescription());
                        setLoading(false);
                        Toast.makeText(EditProfileActivity.this, "เกิดข้อผิดพลาดในการอัปโหลดรูปภาพ", Toast.LENGTH_LONG).show();
                    }

                    @Override public void onStart(String requestId) {}
                    @Override public void onProgress(String requestId, long bytes, long totalBytes) {}
                    @Override public void onReschedule(String requestId, ErrorInfo error) {}
                }).dispatch();
    }

    // =======================================================
    // =====    ฟังก์ชัน updateProfileData ที่แก้ไขแล้ว    =====
    // =======================================================
    private void updateProfileData(String imageUri) {
        String gender;
        if (binding.rbMale.isChecked()) {
            gender = "Male";
        } else if (binding.rbFemale.isChecked()) {
            gender = "Female";
        } else {
            setLoading(false);
            Toast.makeText(this, "กรุณาเลือกเพศ", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> profileUpdates = new HashMap<>();
        profileUpdates.put("nickname", binding.etNickname.getText().toString().trim());

        // บันทึกอายุเป็น String เหมือนเดิม ตามโค้ดเดิมของจ่า
        profileUpdates.put("age", binding.etAge.getText().toString().trim());
        profileUpdates.put("gender", gender);

        // vvvvvvvvvv [ จุดแก้ไขที่สำคัญ: ใช้ key "imageUri" เหมือนเดิม ] vvvvvvvvvv
        profileUpdates.put("imageUri", imageUri);
        // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

        // vvvvvvvvvv [ จุดแก้ไขที่สำคัญ: เช็คสถานะจาก UI ที่มองเห็น ] vvvvvvvvvv
        // ถ้าช่อง major มองเห็นได้ แสดงว่าเป็น Student
        if (binding.etMajor.getVisibility() == View.VISIBLE) {
            profileUpdates.put("status", "Student"); // <-- บันทึกสถานะที่ถูกต้อง
            profileUpdates.put("major", binding.etMajor.getText().toString().trim());
        }
        // ถ้าช่อง occupation มองเห็นได้ แสดงว่าเป็น General Public
        else if (binding.etOccupation.getVisibility() == View.VISIBLE) {
            profileUpdates.put("status", "General Public"); // <-- บันทึกสถานะที่ถูกต้อง
            profileUpdates.put("occupation", binding.etOccupation.getText().toString().trim());
        }
        // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

        userRef.updateChildren(profileUpdates).addOnCompleteListener(task -> {
            setLoading(false);
            if (task.isSuccessful()) {
                Toast.makeText(this, "บันทึกข้อมูลสำเร็จ!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "บันทึกข้อมูลล้มเหลว", Toast.LENGTH_SHORT).show();
                Log.e("FirebaseUpdate", "Failed to update profile", task.getException());
            }
        });
    }


    // =========================================================
    // =====    ฟังก์ชัน loadCurrentProfileData ที่แก้ไขแล้ว    =====
    // =========================================================
    private void loadCurrentProfileData() {
        setLoading(true);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                try {
                    if (isFinishing() || isDestroyed()) { return; }

                    if (snapshot.exists()) {
                        User user = snapshot.getValue(User.class);
                        if (user != null) {
                            binding.etNickname.setText(user.getNickname());

                            // vvvvvvvvvvvvv [ จุดแก้ไขที่ 1: แก้บั๊กแอปเด้งตอนแสดงผลอายุ ] vvvvvvvvvvvvv
                            // user.getAge() เป็น String อยู่แล้วในโค้ดเดิมของจ่า ไม่ต้องแปลง
                            binding.etAge.setText(user.getAge());
                            // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

                            // vvvvvvvvvvvvv [ จุดแก้ไขที่ 2: แปลสถานะเป็นภาษาไทย ] vvvvvvvvvvvvv
                            String statusFromDb = user.getStatus();
                            String statusDisplay;
                            if ("Student".equals(statusFromDb)) {
                                statusDisplay = "นักศึกษา";
                            } else if ("General Public".equals(statusFromDb)) {
                                statusDisplay = "บุคคลทั่วไป";
                            } else {
                                statusDisplay = "ไม่ระบุ";
                            }
                            binding.tvStatus.setText(statusDisplay); // <<< แสดงผลเป็นภาษาไทย
                            // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

                            if (user.getGender() != null) {
                                if ("Male".equals(user.getGender())) {
                                    binding.rbMale.setChecked(true);
                                } else if ("Female".equals(user.getGender())) {
                                    binding.rbFemale.setChecked(true);
                                }
                            }

                            // vvvvvvvvvv [ จุดแก้ไขที่สำคัญ: ใช้ key "getImageUri" เหมือนเดิม ] vvvvvvvvvv
                            currentImageUri = user.getImageUri();
                            // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
                            Glide.with(EditProfileActivity.this)
                                    .load(currentImageUri)
                                    .circleCrop()
                                    .placeholder(R.drawable.baseline_account_circle_24)
                                    .error(R.drawable.baseline_account_circle_24)
                                    .into(binding.imgProfile);

                            // ใช้ statusFromDb (ภาษาอังกฤษ) ในการควบคุม UI (โค้ดส่วนนี้ถูกต้องอยู่แล้ว)
                            if ("Student".equals(statusFromDb)) {
                                binding.etMajor.setVisibility(View.VISIBLE);
                                binding.etOccupation.setVisibility(View.GONE);
                                binding.etMajor.setText(user.getMajor());
                            } else if ("General Public".equals(statusFromDb)) {
                                binding.etMajor.setVisibility(View.GONE);
                                binding.etOccupation.setVisibility(View.VISIBLE);
                                binding.etOccupation.setText(user.getOccupation());
                            } else {
                                binding.etMajor.setVisibility(View.GONE);
                                binding.etOccupation.setVisibility(View.GONE);
                            }
                        }
                    } else {
                        Toast.makeText(EditProfileActivity.this, "ไม่พบข้อมูลโปรไฟล์", Toast.LENGTH_LONG).show();
                        finish();
                    }
                } finally {
                    setLoading(false);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                try {
                    if (isFinishing() || isDestroyed()) { return; }
                    Log.e("FirebaseLoad", "Failed to load profile: " + error.getMessage());
                    Toast.makeText(EditProfileActivity.this, "ไม่สามารถโหลดข้อมูลโปรไฟล์ได้", Toast.LENGTH_SHORT).show();
                } finally {
                    setLoading(false);
                }
            }
        });
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            binding.progressBar.setVisibility(View.VISIBLE);
            binding.contentScrollView.setVisibility(View.GONE);
        } else {
            binding.progressBar.setVisibility(View.GONE);
            binding.contentScrollView.setVisibility(View.VISIBLE);
        }
    }

    private void logoutUser() {
        mAuth.signOut();
        Toast.makeText(this, "ออกจากระบบแล้ว", Toast.LENGTH_SHORT).show();
        goToLoginActivity();
    }

    private void goToLoginActivity() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
