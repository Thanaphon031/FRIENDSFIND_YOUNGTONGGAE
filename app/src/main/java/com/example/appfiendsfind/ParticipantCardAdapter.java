package com.example.appfiendsfind;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import java.util.List;

// ใช้ Adapter ตัวเดิมนี้ถูกต้องแล้ว!
public class ParticipantCardAdapter extends RecyclerView.Adapter<ParticipantCardAdapter.CardViewHolder> {

    private final Context context;
    private final List<ParticipantData> participantDataList;

    public ParticipantCardAdapter(Context context, List<ParticipantData> participantDataList) {
        this.context = context;
        this.participantDataList = participantDataList;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // ใช้ Layout ของคุณ ถูกต้องแล้ว!
        View view = LayoutInflater.from(context).inflate(R.layout.item_activity_participant_card, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        ParticipantData data = participantDataList.get(position);
        User user = data.getUser();

        if (user == null) return;

        // ไม่ต้องมีโค้ดเกี่ยวกับรูปและชื่อสถานที่อีกต่อไป เพราะมันถูกลบจาก XML แล้ว

        // ตั้งค่าข้อมูล User (ซ้าย)
        holder.tvNicknameInCard.setText(user.getNickname());
        holder.tvAgeInCard.setText("อายุ: " + user.getAge());

        String majorOrOccupation;
        if ("Student".equals(user.getStatus())) {
            majorOrOccupation = "สาขา: " + user.getMajor();
        } else if ("General Public".equals(user.getStatus())) {
            majorOrOccupation = "อาชีพ: " + user.getOccupation();
        } else {
            majorOrOccupation = "สถานะ: ไม่ระบุ";
        }
        holder.tvMajorInCard.setText(majorOrOccupation);

        Glide.with(context)
                .load(user.getImageUri())
                .circleCrop()
                .placeholder(R.drawable.baseline_account_circle_24)
                .into(holder.imgProfileInCard);

        // ตั้งค่าข้อมูลกิจกรรม (ขวา)
        holder.tvActivityNameInCard.setText(data.getActivityName());
        holder.tvDateInCard.setText(data.getActivityDate());
        holder.tvTimeInCard.setText(data.getSelectedTime());
    }

    @Override
    public int getItemCount() {
        return participantDataList.size();
    }


    public static class CardViewHolder extends RecyclerView.ViewHolder {
        // ลบการประกาศ View ที่ไม่ใช้ออก
        TextView tvNicknameInCard, tvAgeInCard, tvMajorInCard;
        TextView tvActivityNameInCard, tvDateInCard, tvTimeInCard;
        ShapeableImageView imgProfileInCard;

        public CardViewHolder(@NonNull View itemView) {
            super(itemView);
            // ลบ findViewById ของ View ที่ลบออกไปแล้ว
            tvNicknameInCard = itemView.findViewById(R.id.tvNicknameInCard);
            tvAgeInCard = itemView.findViewById(R.id.tvAgeInCard);
            tvMajorInCard = itemView.findViewById(R.id.tvMajorInCard);
            tvActivityNameInCard = itemView.findViewById(R.id.tvActivityNameInCard);
            tvDateInCard = itemView.findViewById(R.id.tvDateInCard);
            tvTimeInCard = itemView.findViewById(R.id.tvTimeInCard);
            imgProfileInCard = itemView.findViewById(R.id.imgProfileInCard);
        }
    }
}
