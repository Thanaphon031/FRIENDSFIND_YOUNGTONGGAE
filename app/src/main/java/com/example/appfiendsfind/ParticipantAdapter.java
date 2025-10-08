package com.example.appfiendsfind;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView; // <<< แก้ไขกลับมาใช้ ImageView ธรรมดา
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import java.util.List;

// Adapter ทำหน้าที่จัดการข้อมูลและสร้าง View สำหรับแต่ละรายการใน RecyclerView
public class ParticipantAdapter extends RecyclerView.Adapter<ParticipantAdapter.ParticipantViewHolder> {

    private final Context context;
    private final List<User> participantList;

    // Constructor: รับ Context และ List ของข้อมูล (User) ที่จะแสดงผล
    public ParticipantAdapter(Context context, List<User> participantList) {
        this.context = context;
        this.participantList = participantList;
    }

    // 1. สร้าง ViewHolder โดยการ inflate layout 'item_participant.xml'
    @NonNull
    @Override
    public ParticipantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_participant, parent, false);
        return new ParticipantViewHolder(view);
    }

    // 2. นำข้อมูลจาก List (ตามตำแหน่ง 'position') มาใส่ใน View ของ ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ParticipantViewHolder holder, int position) {
        // ดึงข้อมูล User ณ ตำแหน่งนั้นๆ
        User participant = participantList.get(position);
        if (participant == null) return; // ป้องกัน NullPointerException

        // นำข้อมูลไปใส่ใน View
        holder.nicknameTextView.setText(participant.getNickname());

        // สร้างข้อความสถานะ (เช่น "สาขา: วิศวกรรมคอมพิวเตอร์" หรือ "อาชีพ: โปรแกรมเมอร์")
        String statusInfo;
        if ("Student".equals(participant.getStatus())) {
            statusInfo = "สาขา: " + (participant.getMajor() != null ? participant.getMajor() : "ไม่ระบุ");
        } else if ("General Public".equals(participant.getStatus())) {
            statusInfo = "อาชีพ: " + (participant.getOccupation() != null ? participant.getOccupation() : "ไม่ระบุ");
        } else {
            statusInfo = "สถานะ: ไม่ระบุ";
        }
        holder.statusTextView.setText(statusInfo);

        // ใช้ Glide ในการโหลดรูปภาพจาก URL มาแสดง
        Glide.with(context)
                .load(participant.getImageUri()) // ดึง URL รูปจาก User object
                .circleCrop() // ทำให้รูปเป็นวงกลม
                .placeholder(R.drawable.baseline_account_circle_24) // รูป Default ขณะโหลด
                .error(R.drawable.baseline_account_circle_24) // รูป Default หากโหลดไม่สำเร็จ
                .into(holder.profileImageView);

        // ลบ OnClickListener ที่สร้างปัญหาออกไปทั้งหมด
        // เพื่อป้องกันการเข้าร่วมกิจกรรมโดยไม่ได้ตั้งใจ
        holder.itemView.setOnClickListener(null);
        holder.itemView.setClickable(false);
    }

    // 3. คืนค่าจำนวนรายการทั้งหมดใน List
    @Override
    public int getItemCount() {
        return participantList.size();
    }


    // คลาส ViewHolder: ทำหน้าที่เก็บ View ต่างๆ ของ Layout 'item_participant.xml'
    public static class ParticipantViewHolder extends RecyclerView.ViewHolder {
        // vvvvvvvvvv แก้ไขกลับมาใช้ ImageView ธรรมดาให้ตรงกับ XML vvvvvvvvvv
        ImageView profileImageView;
        // ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
        TextView nicknameTextView;
        TextView statusTextView;

        public ParticipantViewHolder(@NonNull View itemView) {
            super(itemView);
            // เชื่อม View กับ ID ที่เราตั้งไว้ใน XML
            // ตอนนี้เส้นใต้สีแดงจะหายไปแล้ว เพราะชนิดของ View ตรงกัน
            profileImageView = itemView.findViewById(R.id.imgParticipantProfile);
            nicknameTextView = itemView.findViewById(R.id.tvParticipantNickname);
            statusTextView = itemView.findViewById(R.id.tvParticipantStatus);
        }
    }
}
