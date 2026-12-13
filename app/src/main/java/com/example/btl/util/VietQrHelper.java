package com.example.btl.util;

import android.net.Uri;

/**
 * Tạo đường dẫn ảnh VietQR động (chuẩn Napas) theo ngân hàng, STK, số tiền và nội dung chuyển khoản.
 */
public class VietQrHelper {

    public static String buildQrUrl(String bankId, String accountNo, String accountName,
                                    double amount, String transferNote) {
        String bank = (bankId == null || bankId.trim().isEmpty()) ? "MB" : bankId.trim();
        String acc = (accountNo == null || accountNo.trim().isEmpty()) ? "0901234567" : accountNo.trim();
        String name = (accountName == null || accountName.trim().isEmpty()) ? "CHU TRO" : accountName.trim();
        long roundedAmount = Math.max(0, Math.round(amount));

        return "https://img.vietqr.io/image/" + bank + "-" + acc + "-compact2.png"
                + "?amount=" + roundedAmount
                + "&addInfo=" + Uri.encode(transferNote)
                + "&accountName=" + Uri.encode(name);
    }
}
