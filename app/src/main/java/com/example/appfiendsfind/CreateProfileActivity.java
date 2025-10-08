package com.example.appfiendsfind;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.appfiendsfind.databinding.ActivityCreateProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

// --- Import ที่จำเป็นสำหรับ Cloudinary v2 ---
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
// --- สิ้นสุด Import ---

import java.util.HashMap;
import java.util.Map;

public class CreateProfileActivity extends AppCompatActivity {

    private ActivityCreateProfileBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference userDatabaseRef;
    private Uri imageUri;
    private ProgressDialog progressDialog;

    private final ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    imageUri = result.getData().getData();
                    binding.profileImage.setImageURI(imageUri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            goToLogin();
            return;
        }

        progressDialog = new ProgressDialog(this);
        progressDialog.setTitle("กำลังสร้างโปรไฟล์");
        progressDialog.setCancelable(false);

        userDatabaseRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());
        setupListeners();
    }

    private void setupListeners() {
        binding.profileImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            activityResultLauncher.launch(intent);
        });

        binding.statusRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.student_button) {
                binding.majorLayout.setVisibility(View.VISIBLE);
                binding.occupationLayout.setVisibility(View.GONE);
                binding.occupationLabel.setText("");
            } else if (checkedId == R.id.generalpublic_button) {
                binding.majorLayout.setVisibility(View.GONE);
                binding.occupationLayout.setVisibility(View.VISIBLE);
                binding.majorLabel.setText("");
            }
        });

        binding.createButton.setOnClickListener(v -> validateAndSaveProfile());
    }

    private void validateAndSaveProfile() {
        String nickname = binding.nicknameLabel.getText().toString().trim();
        String age = binding.ageLabel.getText().toString().trim();

        if (nickname.isEmpty() || age.isEmpty() || binding.genderRadioGroup.getCheckedRadioButtonId() == -1 || binding.statusRadioGroup.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "กรุณากรอกข้อมูลที่จำเป็นให้ครบถ้วน", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.createButton.setEnabled(false);
        progressDialog.setMessage("กำลังเตรียมข้อมูล...");
        progressDialog.show();

        if (imageUri != null) {
            uploadToCloudinary(imageUri);
        } else {
            saveProfileData(null);
        }
    }

    // ฟังก์ชันอัปโหลด Cloudinary ไม่มีการเปลี่ยนแปลง
    private void uploadToCloudinary(Uri imageUri) {
        progressDialog.setMessage("กำลังอัปโหลดรูปภาพ...");
        new Thread(() -> {
            try {
                Map<String, String> config = new HashMap<>();
                config.put("cloud_name", "dnzvpzilv");
                config.put("api_key", "462284181612454");
                config.put("api_secret", "OxVgtkKN6bmDCJOE9nGrerrUPiY");

                Cloudinary cloudinary = new Cloudinary(config);
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    byteStream.write(buffer, 0, bytesRead);
                }
                byte[] imageBytes = byteStream.toByteArray();
                Map uploadResult = cloudinary.uploader().upload(imageBytes, ObjectUtils.emptyMap());
                String uploadedImageUrl = (String) uploadResult.get("secure_url");
                Log.d("Cloudinary", "Upload Success! URL: " + uploadedImageUrl);
                runOnUiThread(() -> saveProfileData(uploadedImageUrl));
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    binding.createButton.setEnabled(true);
                    Toast.makeText(CreateProfileActivity.this, "เกิดข้อผิดพลาดในการอัปโหลด: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }


    // =====================================================================
    // =====      ฟังก์ชัน saveProfileData ที่แก้ไขแล้ว 100% ถูกต้อง     =====
    // =====================================================================
    private void saveProfileData(String imageFileUrl) {
        progressDialog.setMessage("กำลังบันทึกข้อมูล...");

        String nickname = binding.nicknameLabel.getText().toString().trim();
        String age = binding.ageLabel.getText().toString().trim();
        RadioButton selectedGender = findViewById(binding.genderRadioGroup.getCheckedRadioButtonId());
        String gender = selectedGender.getText().toString();

        // --- ส่วนแก้ไขที่ 1: การดึงและแปลงข้อมูลสถานะ (Status) ---
        int selectedStatusId = binding.statusRadioGroup.getCheckedRadioButtonId();
        String statusToSave; // ตัวแปรสำหรับเก็บค่าภาษาอังกฤษที่จะบันทึก
        String major = "";
        String occupation = "";

        // เช็คจาก ID ของปุ่ม ไม่ใช่จากข้อความ
        if (selectedStatusId == R.id.student_button) {
            statusToSave = "Student"; // <-- บันทึกเป็นภาษาอังกฤษ
            major = binding.majorLabel.getText().toString().trim();
        } else if (selectedStatusId == R.id.generalpublic_button) {
            statusToSave = "General Public"; // <-- บันทึกเป็นภาษาอังกฤษ
            occupation = binding.occupationLabel.getText().toString().trim();
        } else {
            statusToSave = "ไม่ระบุ"; // กรณีสำรอง
        }

        // --- ส่วนแก้ไขที่ 2: การสร้าง Map เพื่อบันทึกข้อมูล ---
        Map<String, Object> profileUpdates = new HashMap<>();
        profileUpdates.put("nickname", nickname);
        profileUpdates.put("age", age);
        profileUpdates.put("gender", gender);
        profileUpdates.put("status", statusToSave); // <-- ใช้ค่าภาษาอังกฤษที่แปลงแล้ว

        // --- ส่วนแก้ไขที่ 3: ใช้ Key "imageUri" ให้ตรงกับหน้าอื่น ---
        if (imageFileUrl != null) {
            profileUpdates.put("imageUri", imageFileUrl); // <--- แก้ Key เป็น "imageUri"
        } else {
            profileUpdates.put("imageUri", ""); // ใส่ค่าว่างถ้าไม่มีรูป
        }

        // บันทึก major และ occupation ให้ถูกต้อง
        profileUpdates.put("major", major);
        profileUpdates.put("occupation", occupation);

        // --- ส่วนที่ 4: การบันทึกข้อมูลลง Firebase ---
        userDatabaseRef.updateChildren(profileUpdates).addOnCompleteListener(task -> {
            progressDialog.dismiss();
            if (task.isSuccessful()) {
                Toast.makeText(this, "สร้างโปรไฟล์สำเร็จ!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, HomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "บันทึกข้อมูลล้มเหลว: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                binding.createButton.setEnabled(true);
            }
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
