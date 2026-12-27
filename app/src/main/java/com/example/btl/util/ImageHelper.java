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
 * Tiện ích lưu ảnh chụp từ Camera / chọn từ Thư viện vào bộ nhớ riêng của app,
 * nạp ảnh phòng (drawable mẫu, file nội bộ, URL) và mở xem phóng to.
 */
public class ImageHelper {

    public static final String DRAWABLE_PREFIX = "drawable://";
    private static final int MAX_DIMENSION = 1600;

    public static String saveBitmap(Context context, Bitmap bitmap, String prefix) {
        if (bitmap == null) return "";
        try {
            Bitmap scaled = scaleDownIfNeeded(bitmap);
            File dir = new File(context.getFilesDir(), "images");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, prefix + "_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            }
            if (scaled != bitmap) {
                scaled.recycle();
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    public static String copyFromUri(Context context, Uri uri, String prefix) {
        if (uri == null) return "";
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) return "";
                BitmapFactory.decodeStream(is, null, bounds);
            }

            int sampleSize = 1;
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxSide / sampleSize > MAX_DIMENSION) {
                sampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize;
            Bitmap bmp;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) return "";
                bmp = BitmapFactory.decodeStream(is, null, opts);
            }
            if (bmp == null) return "";
            String path = saveBitmap(context, bmp, prefix);
            bmp.recycle();
            return path;
        } catch (Exception e) {
            return "";
        }
    }

    private static Bitmap scaleDownIfNeeded(Bitmap bitmap) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int maxSide = Math.max(w, h);
        if (maxSide <= MAX_DIMENSION) return bitmap;
        float ratio = (float) MAX_DIMENSION / (float) maxSide;
        return Bitmap.createScaledBitmap(bitmap, Math.round(w * ratio), Math.round(h * ratio), true);
    }

    public static int resolveDrawableResId(Context context, String path) {
        if (context == null || path == null || !path.startsWith(DRAWABLE_PREFIX)) return 0;
        String name = path.substring(DRAWABLE_PREFIX.length()).trim();
        switch (name) {
            case "sample_room_1":
                return com.example.btl.R.drawable.sample_room_1;
            case "sample_room_2":
                return com.example.btl.R.drawable.sample_room_2;
            case "sample_room_3":
                return com.example.btl.R.drawable.sample_room_3;
            case "sample_room_4":
                return com.example.btl.R.drawable.sample_room_4;
            case "sample_room_5":
                return com.example.btl.R.drawable.sample_room_5;
            case "sample_room_6":
                return com.example.btl.R.drawable.sample_room_6;
            default:
                return 0;
        }
    }

    public static boolean hasImage(Context context, String path) {
        if (path == null || path.trim().isEmpty()) return false;
        if (path.startsWith("http://") || path.startsWith("https://")) return true;
        if (path.startsWith(DRAWABLE_PREFIX)) {
            return resolveDrawableResId(context, path) != 0;
        }
        return new File(path).exists();
    }

    public static void loadInto(Context context, String path, ImageView target, int placeholderResId) {
        if (context == null || target == null) return;
        if (!hasImage(context, path)) {
            Glide.with(context).clear(target);
            if (placeholderResId != 0) {
                target.setImageResource(placeholderResId);
            } else {
                target.setImageDrawable(null);
            }
            return;
        }

        if (path.startsWith(DRAWABLE_PREFIX)) {
            int resId = resolveDrawableResId(context, path);
            if (placeholderResId != 0) {
                Glide.with(context).load(resId).placeholder(placeholderResId).centerCrop().into(target);
            } else {
                Glide.with(context).load(resId).centerCrop().into(target);
            }
        } else if (path.startsWith("http://") || path.startsWith("https://")) {
            if (placeholderResId != 0) {
                Glide.with(context).load(path).placeholder(placeholderResId).centerCrop().into(target);
            } else {
                Glide.with(context).load(path).centerCrop().into(target);
            }
        } else {
            File file = new File(path);
            if (placeholderResId != 0) {
                Glide.with(context).load(file).placeholder(placeholderResId).centerCrop().into(target);
            } else {
                Glide.with(context).load(file).centerCrop().into(target);
            }
        }
    }

    public static void showZoomDialog(Context context, String title, String imagePathOrUrl) {
        if (!hasImage(context, imagePathOrUrl)) return;

        ImageView imageView = new ImageView(context);
        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setPadding(24, 24, 24, 24);

        if (imagePathOrUrl.startsWith(DRAWABLE_PREFIX)) {
            int resId = resolveDrawableResId(context, imagePathOrUrl);
            if (resId != 0) {
                Glide.with(context).load(resId).into(imageView);
            }
        } else if (imagePathOrUrl.startsWith("http://") || imagePathOrUrl.startsWith("https://")) {
            Glide.with(context).load(imagePathOrUrl).into(imageView);
        } else {
            Glide.with(context).load(new File(imagePathOrUrl)).into(imageView);
        }

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(imageView)
                .setPositiveButton("Đóng", null)
                .show();
    }
}
