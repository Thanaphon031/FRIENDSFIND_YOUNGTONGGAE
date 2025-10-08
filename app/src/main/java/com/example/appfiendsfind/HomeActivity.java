package com.example.appfiendsfind;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;import android.widget.Toast;
import android.app.AlertDialog;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.appfiendsfind.databinding.ActivityHomeBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference rootRef, usersRef, activityGroupsRef, userActivitiesRef;
    private ValueEventListener currentActivityListener;
    private String currentActivityId;

    private ParticipantCardAdapter participantCardAdapter;
    private List<ParticipantData> participantDataList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            goToLoginActivity();
            return;
        }

        initFirebase();
        setupRecyclerView();
        setupClickListeners();

        binding.btnHome.setSelected(true);
        // vvvvvvv [ ลบการเรียกใช้จาก onCreate ] vvvvvvv
        // loadUserProfileHeader();
        // loadUserJoinedActivity();
        // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
    }

    // =========================================================================
    // =====    หัวใจของการแก้ไข: ใช้ onResume() ในการโหลดข้อมูลใหม่    =====
    // =========================================================================
    @Override
    protected void onResume() {
        super.onResume();
        // สั่งให้โหลดข้อมูลโปรไฟล์ส่วนหัวและข้อมูลกิจกรรมใหม่ทุกครั้งที่หน้านี้กลับมาแสดงผล
        loadUserProfileHeader();
        loadUserJoinedActivity();
    }
    // =========================================================================

    private void initFirebase() {
        rootRef = FirebaseDatabase.getInstance().getReference();
        usersRef = rootRef.child("Users");
        activityGroupsRef = rootRef.child("activity_groups");
        userActivitiesRef = rootRef.child("user_activities");
    }

    private void setupRecyclerView() {
        participantDataList = new ArrayList<>();
        participantCardAdapter = new ParticipantCardAdapter(this, participantDataList);
        binding.rvParticipants.setAdapter(participantCardAdapter);
        binding.rvParticipants.setNestedScrollingEnabled(false);
    }

    private void setupClickListeners() {
        binding.btnHome.setOnClickListener(v -> {});
        binding.btnActivities.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, ChooseActivity.class)));
        binding.btnProfile.setOnClickListener(v -> startActivity(new Intent(HomeActivity.this, EditProfileActivity.class)));

        binding.btnLeaveActivity.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("ยืนยันการออกจากกิจกรรม")
                    .setMessage("คุณแน่ใจหรือไม่ว่าต้องการออกจากกิจกรรมนี้?")
                    .setPositiveButton("ยืนยัน", (dialog, which) -> leaveActivity())
                    .setNegativeButton("ยกเลิก", null)
                    .show();
        });
    }

    private void leaveActivity() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null || currentActivityId == null || currentActivityId.isEmpty()) {
            Toast.makeText(this, "ไม่พบข้อมูลกิจกรรมที่จะออก", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        Map<String, Object> updates = new HashMap<>();
        updates.put("/user_activities/" + userId, null);
        updates.put("/activity_groups/" + currentActivityId + "/participants/" + userId, null);

        rootRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "ออกจากกิจกรรมแล้ว", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "เกิดข้อผิดพลาดในการออกจากกิจกรรม", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadUserJoinedActivity() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;
        String userId = currentUser.getUid();

        // ใช้ addListenerForSingleValueEvent เพื่อป้องกันการโหลดซ้ำซ้อนเมื่อข้อมูลเปลี่ยนจากที่อื่น
        userActivitiesRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (currentActivityListener != null && currentActivityId != null) {
                    activityGroupsRef.child(currentActivityId).removeEventListener(currentActivityListener);
                }

                if (snapshot.exists() && snapshot.getValue() != null) {
                    currentActivityId = snapshot.getValue(String.class);
                    if (currentActivityId != null && !currentActivityId.isEmpty()) {
                        loadActivityGroupAndParticipants(currentActivityId);
                    } else {
                        showEmptyState();
                    }
                } else {
                    showEmptyState();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeActivity", "Cannot load user activity", error.toException());
                showEmptyState();
            }
        });
    }

    private void showEmptyState() {
        binding.tvWelcomeHome.setVisibility(View.VISIBLE);
        binding.activityScrollView.setVisibility(View.GONE);
    }

    private void showActivityState() {
        binding.tvWelcomeHome.setVisibility(View.GONE);
        binding.activityScrollView.setVisibility(View.VISIBLE);
    }

    private void loadActivityGroupAndParticipants(String activityGroupId) {
        // ใช้ addListenerForSingleValueEvent เพื่อให้มั่นใจว่าโหลดข้อมูลแค่ครั้งเดียวต่อการเรียกใน onResume
        currentActivityListener = activityGroupsRef.child(activityGroupId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    showEmptyState();
                    return;
                }

                showActivityState();

                String stadiumName = snapshot.child("stadiumName").getValue(String.class);
                String activityName = snapshot.child("activityName").getValue(String.class);
                String stadiumImageName = snapshot.child("stadiumImageName").getValue(String.class);
                String activityDate = snapshot.child("activityDate").getValue(String.class);

                binding.tvSelectedStadiumName.setText(stadiumName);
                if (stadiumImageName != null) {
                    int imageResId = getResources().getIdentifier(stadiumImageName, "drawable", getPackageName());
                    binding.imgSelectedStadium.setImageResource(imageResId != 0 ? imageResId : R.drawable.logomain);
                }

                DataSnapshot participantsNode = snapshot.child("participants");

                if (!participantsNode.exists() || !participantsNode.hasChildren()) {
                    participantDataList.clear(); // ล้างข้อมูลเก่า
                    participantCardAdapter.notifyDataSetChanged();
                    binding.btnLeaveActivity.setVisibility(View.VISIBLE); // ยังคงแสดงปุ่มออก แม้ไม่มีคนอื่น
                    return;
                }

                binding.btnLeaveActivity.setVisibility(View.VISIBLE);

                List<DataSnapshot> sortedParticipantSnapshots = new ArrayList<>();
                for (DataSnapshot participantSnap : participantsNode.getChildren()) {
                    sortedParticipantSnapshots.add(participantSnap);
                }

                Collections.sort(sortedParticipantSnapshots, Comparator.comparing(snap -> {
                    String time = snap.child("selectedTime").getValue(String.class);
                    return time != null ? time : "";
                }));

                int participantCount = sortedParticipantSnapshots.size();
                final Map<String, User> loadedUsers = new HashMap<>();
                final CountDownLatch latch = new CountDownLatch(participantCount);

                for (DataSnapshot participantSnap : sortedParticipantSnapshots) {
                    String userId = participantSnap.getKey();
                    if (userId == null) {
                        latch.countDown();
                        continue;
                    }
                    usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot userSnapshot) {
                            if (userSnapshot.exists()) {
                                User user = userSnapshot.getValue(User.class);

                                if (user != null) {
                                    loadedUsers.put(userId, user);
                                }
                            }
                            latch.countDown();
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            latch.countDown();
                        }
                    });
                }

                new Thread(() -> {
                    try {
                        latch.await();
                        runOnUiThread(() -> {
                            participantDataList.clear();
                            for (DataSnapshot finalSnap : sortedParticipantSnapshots) {
                                String userId = finalSnap.getKey();
                                if (userId != null && loadedUsers.containsKey(userId)) {
                                    User user = loadedUsers.get(userId);
                                    String selectedTime = finalSnap.child("selectedTime").getValue(String.class);
                                    participantDataList.add(new ParticipantData(stadiumName, activityName, activityDate, selectedTime, user, stadiumImageName));
                                }
                            }
                            participantCardAdapter.notifyDataSetChanged();
                        });
                    } catch (InterruptedException e) {
                        Log.e("HomeActivity", "Latch await interrupted", e);
                    }
                }).start();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("HomeActivity", "Cannot load activity group", error.toException());
                showEmptyState();
            }
        });
    }

    private void loadUserProfileHeader() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;
        String userId = currentUser.getUid();

        // ใช้ addListenerForSingleValueEvent เพื่อให้มั่นใจว่าโหลดข้อมูลแค่ครั้งเดียวต่อการเรียกใน onResume
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user == null) return;
                    binding.tvNickname.setText(user.getNickname());
                    binding.tvAge.setText("อายุ: " + user.getAge());
                    Glide.with(HomeActivity.this)
                            .load(user.getImageUri())
                            .circleCrop()
                            .placeholder(R.drawable.baseline_account_circle_24)
                            .error(R.drawable.baseline_account_circle_24)
                            .into(binding.imgProfile);

                    String statusText;
                    if ("Student".equals(user.getStatus())) {
                        statusText = "สาขา: " + user.getMajor();
                    } else if ("General Public".equals(user.getStatus())) {
                        statusText = "สถานะ: " + user.getOccupation();
                    } else {
                        statusText = "สถานะ: ไม่ระบุ";
                    }
                    binding.tvMajorOccupation.setText(statusText);
                } else {
                    // ถ้าไม่มีข้อมูลโปรไฟล์ ให้ไปหน้าสร้างโปรไฟล์
                    startActivity(new Intent(HomeActivity.this, CreateProfileActivity.class));
                    finish();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(HomeActivity.this, "ไม่สามารถโหลดข้อมูลโปรไฟล์ได้", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void goToLoginActivity() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
