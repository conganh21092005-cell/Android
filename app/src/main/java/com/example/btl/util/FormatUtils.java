package com.example.btl.util;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.example.btl.R;
import com.example.btl.data.entity.Issue;
import com.example.btl.data.entity.Room;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class FormatUtils {

    private static final Locale VI_LOCALE = new Locale("vi", "VN");

    public static String money(double amount) {
        NumberFormat nf = NumberFormat.getInstance(VI_LOCALE);
        nf.setMaximumFractionDigits(0);
        return nf.format(Math.round(amount)) + " đ";
    }

    public static String dateTime(long millis) {
        if (millis <= 0) return "";
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    public static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    /** Trả về số ngày còn lại đến ngày hết hạn yyyy-MM-dd (so sánh theo ngày lịch, bỏ qua giờ); <= 0 nếu đã đến hoặc qua hạn */
    public static long daysUntil(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) return 999;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            Date target = sdf.parse(isoDate.trim());
            Date today = sdf.parse(todayIso());
            if (target == null || today == null) return 999;
            long diff = target.getTime() - today.getTime();
            return Math.round(diff / (double) TimeUnit.DAYS.toMillis(1));
        } catch (Exception e) {
            return 999;
        }
    }

    /** Kiểm tra hôm nay đã đúng/hết thời hạn hợp đồng chưa (today >= endDate -> được hoàn cọc) */
    public static boolean isContractTermCompleted(String endDateIso) {
        return daysUntil(endDateIso) <= 0;
    }

    public static String roomStatusLabel(String status) {
        if (status == null) return "Không rõ";
        switch (status) {
            case Room.STATUS_AVAILABLE: return "Trống";
            case Room.STATUS_DEPOSITED: return "Đã cọc";
            case Room.STATUS_OCCUPIED: return "Đang ở";
            case Room.STATUS_MAINTENANCE: return "Đang sửa chữa";
            default: return status;
        }
    }

    public static int roomStatusColor(Context context, String status) {
        if (status == null) return ContextCompat.getColor(context, R.color.text_secondary);
        switch (status) {
            case Room.STATUS_AVAILABLE: return ContextCompat.getColor(context, R.color.status_available);
            case Room.STATUS_DEPOSITED: return ContextCompat.getColor(context, R.color.status_deposited);
            case Room.STATUS_OCCUPIED: return ContextCompat.getColor(context, R.color.status_occupied);
            case Room.STATUS_MAINTENANCE: return ContextCompat.getColor(context, R.color.status_maintenance);
            default: return ContextCompat.getColor(context, R.color.text_secondary);
        }
    }

    public static int roomStatusBgColor(Context context, String status) {
        if (status == null) return ContextCompat.getColor(context, R.color.card_bg);
        switch (status) {
            case Room.STATUS_AVAILABLE: return ContextCompat.getColor(context, R.color.status_available_bg);
            case Room.STATUS_DEPOSITED: return ContextCompat.getColor(context, R.color.status_deposited_bg);
            case Room.STATUS_OCCUPIED: return ContextCompat.getColor(context, R.color.status_occupied_bg);
            case Room.STATUS_MAINTENANCE: return ContextCompat.getColor(context, R.color.status_maintenance_bg);
            default: return ContextCompat.getColor(context, R.color.card_bg);
        }
    }

    public static String issueStatusLabel(String status) {
        if (status == null) return "Đã tiếp nhận";
        switch (status) {
            case Issue.STATUS_RECEIVED: return "Đã tiếp nhận";
            case Issue.STATUS_IN_PROGRESS: return "Đang sửa chữa";
            case Issue.STATUS_COMPLETED: return "Đã hoàn thành";
            default: return status;
        }
    }

    public static int issueStatusColor(Context context, String status) {
        if (Issue.STATUS_COMPLETED.equals(status)) {
            return ContextCompat.getColor(context, R.color.status_available);
        } else if (Issue.STATUS_IN_PROGRESS.equals(status)) {
            return ContextCompat.getColor(context, R.color.status_deposited);
        }
        return ContextCompat.getColor(context, R.color.status_occupied);
    }
}
