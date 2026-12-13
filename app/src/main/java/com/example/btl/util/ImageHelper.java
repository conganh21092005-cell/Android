package com.example.btl.util;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import com.bumptech.glide.Glide;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Tiện ích lưu ảnh chụp từ Camera / chọn từ Thư viện vào bộ nhớ riêng của app và mở xem phóng to.
 */
public class ImageHelper {

    public static String saveBitmap(Context context, Bitmap bitmap, String prefix) {
        if (bitmap == null) return "";
        try {
            File dir = new File(context.getFilesDir(), "images");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, prefix + "_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    public static String copyFromUri(Context context, Uri uri, String prefix) {
        if (uri == null) return "";
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return "";
            Bitmap bmp = BitmapFactory.decodeStream(is);
            return saveBitmap(context, bmp, prefix);
        } catch (Exception e) {
            return "";
        }
    }

    public static void showZoomDialog(Context context, String title, String imagePathOrUrl) {
        ImageView imageView = new ImageView(context);
        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setPadding(24, 24, 24, 24);

        if (imagePathOrUrl != null && imagePathOrUrl.startsWith("http")) {
            Glide.with(context).load(imagePathOrUrl).into(imageView);
        } else if (imagePathOrUrl != null && !imagePathOrUrl.isEmpty()) {
            Glide.with(context).load(new File(imagePathOrUrl)).into(imageView);
        }

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(imageView)
                .setPositiveButton("Đóng", null)
                .show();
    }
}
