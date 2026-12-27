package com.example.btl.util;

import android.util.Patterns;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

public final class ValidationUtils {

    private static final String VN_UPPER =
            "A-ZÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬĐÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴ";
    private static final String VN_LOWER =
            "a-zàáảãạăằắẳẵặâầấẩẫậđèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵ";
    private static final String VN_DIACRITICS =
            "ÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬĐÈÉẺẼẸÊỀẾỂỄỆÌÍỈĨỊÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢÙÚỦŨỤƯỪỨỬỮỰỲÝỶỸỴ"
                    + "àáảãạăằắẳẵặâầấẩẫậđèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵ";

    private static final Pattern VN_FULL_NAME_PATTERN =
            Pattern.compile("^[" + VN_UPPER + "][" + VN_LOWER + "]*( [" + VN_UPPER + "][" + VN_LOWER + "]*)+$");
    private static final Pattern VN_DIACRITIC_PATTERN =
            Pattern.compile(".*[" + VN_DIACRITICS + "].*");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{10,11}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._]{3,30}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^\\d{6,}$");

    private ValidationUtils() {}

    public static String normalizeVietnameseName(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("\\s+", " ");
        return Normalizer.normalize(cleaned, Normalizer.Form.NFC);
    }

    public static String validateVietnameseFullName(String raw) {
        String name = normalizeVietnameseName(raw);
        if (name.isEmpty()) {
            return "Vui lòng nhập họ và tên";
        }
        if (!VN_FULL_NAME_PATTERN.matcher(name).matches()) {
            return "Họ tên phải gồm ít nhất 2 từ, chỉ chứa chữ tiếng Việt và viết hoa chữ cái đầu mỗi từ (VD: Nguyễn Văn An)";
        }
        if (!VN_DIACRITIC_PATTERN.matcher(name).matches()) {
            return "Họ tên phải là tiếng Việt có dấu (VD: Nguyễn Văn An)";
        }
        return null;
    }

    public static String validatePhone(String raw) {
        String phone = raw == null ? "" : raw.trim();
        if (phone.isEmpty()) {
            return "Vui lòng nhập số điện thoại";
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return "Số điện thoại phải gồm 10 hoặc 11 chữ số";
        }
        return null;
    }

    public static String validateUsername(String raw) {
        String username = raw == null ? "" : raw.trim();
        if (username.isEmpty()) {
            return "Vui lòng nhập tên đăng nhập";
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            return "Tên đăng nhập từ 3–30 ký tự, chỉ gồm chữ không dấu, số, dấu chấm hoặc gạch dưới";
        }
        return null;
    }

    public static String validateEmail(String raw) {
        String email = raw == null ? "" : raw.trim();
        if (email.isEmpty()) {
            return "Vui lòng nhập email";
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return "Email không đúng định dạng (VD: ten@gmail.com)";
        }
        return null;
    }

    public static String validatePassword(String raw) {
        String pass = raw == null ? "" : raw.trim();
        if (pass.isEmpty()) {
            return "Vui lòng nhập mật khẩu";
        }
        if (!PASSWORD_PATTERN.matcher(pass).matches()) {
            return "Mật khẩu phải gồm từ 6 chữ số trở lên";
        }
        return null;
    }

    public static String validateIsoDate(String raw, String fieldLabel) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return "Vui lòng nhập " + fieldLabel;
        }
        if (!value.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            return fieldLabel + " phải đúng định dạng yyyy-MM-dd (VD: 2026-12-31)";
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            if (sdf.parse(value) == null) {
                return fieldLabel + " không hợp lệ";
            }
            return null;
        } catch (Exception e) {
            return fieldLabel + " không tồn tại trong lịch";
        }
    }

    public static String validateDateRange(String startRaw, String endRaw) {
        String startErr = validateIsoDate(startRaw, "ngày bắt đầu");
        if (startErr != null) return startErr;
        String endErr = validateIsoDate(endRaw, "ngày kết thúc");
        if (endErr != null) return endErr;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            Date start = sdf.parse(startRaw.trim());
            Date end = sdf.parse(endRaw.trim());
            if (start != null && end != null && end.before(start)) {
                return "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu";
            }
        } catch (Exception e) {
            return "Khoảng ngày hợp đồng không hợp lệ";
        }
        return null;
    }
}
