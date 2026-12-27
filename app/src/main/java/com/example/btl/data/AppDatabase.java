package com.example.btl.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.btl.data.dao.AppDao;
import com.example.btl.data.entity.Announcement;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Invoice;
import com.example.btl.data.entity.Issue;
import com.example.btl.data.entity.Property;
import com.example.btl.data.entity.Room;
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.data.entity.User;
import com.example.btl.data.entity.UtilityReading;
import com.example.btl.util.VietQrHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                User.class,
                Property.class,
                Room.class,
                Contract.class,
                UtilityReading.class,
                Invoice.class,
                Issue.class,
                Announcement.class,
                RoomRequest.class
        },
        version = 5,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract AppDao appDao();

    private static volatile AppDatabase INSTANCE;
    public static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor();

    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE users ADD COLUMN username TEXT");
            db.execSQL("UPDATE users SET username = phone WHERE username IS NULL OR username = ''");
        }
    };

    private static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            // Chỉ giữ duy nhất 1 tài khoản chủ trọ với tên đăng nhập "admin", mật khẩu "123456"
            db.execSQL("DELETE FROM users WHERE role = 'LANDLORD' AND id != (SELECT MIN(id) FROM users WHERE role = 'LANDLORD')");
            db.execSQL("UPDATE users SET username = 'admin', password = '123456' WHERE role = 'LANDLORD'");
        }
    };

    private static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `room_requests` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`type` TEXT, "
                    + "`tenantId` INTEGER NOT NULL, "
                    + "`tenantName` TEXT, "
                    + "`tenantEmail` TEXT, "
                    + "`currentContractId` INTEGER NOT NULL, "
                    + "`currentRoomId` INTEGER NOT NULL, "
                    + "`currentRoomName` TEXT, "
                    + "`targetRoomId` INTEGER NOT NULL, "
                    + "`targetRoomName` TEXT, "
                    + "`note` TEXT, "
                    + "`depositRefundable` INTEGER NOT NULL, "
                    + "`depositAmount` REAL NOT NULL, "
                    + "`status` TEXT, "
                    + "`createdAt` INTEGER NOT NULL)");
        }
    };

    private static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("UPDATE rooms SET assetImagePath = 'drawable://sample_room_1' WHERE roomName = 'P101' AND (assetImagePath IS NULL OR assetImagePath = '')");
            db.execSQL("UPDATE rooms SET assetImagePath = 'drawable://sample_room_2' WHERE roomName = 'P102' AND (assetImagePath IS NULL OR assetImagePath = '')");
            db.execSQL("UPDATE rooms SET assetImagePath = 'drawable://sample_room_3' WHERE roomName = 'P103' AND (assetImagePath IS NULL OR assetImagePath = '')");
            db.execSQL("UPDATE rooms SET assetImagePath = 'drawable://sample_room_4' WHERE roomName = 'P201' AND (assetImagePath IS NULL OR assetImagePath = '')");
            db.execSQL("UPDATE rooms SET assetImagePath = 'drawable://sample_room_5' WHERE roomName = 'P202' AND (assetImagePath IS NULL OR assetImagePath = '')");
            db.execSQL("UPDATE rooms SET assetImagePath = 'drawable://sample_room_6' WHERE roomName = 'P301' AND (assetImagePath IS NULL OR assetImagePath = '')");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = androidx.room.Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "quan_ly_phong_tro.db"
                            )
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                            .fallbackToDestructiveMigration(true)
                            .build();
                    DB_EXECUTOR.execute(() -> seedIfEmpty(INSTANCE.appDao()));
                }
            }
        }
        return INSTANCE;
    }

    /** Khởi tạo sẵn dữ liệu mẫu để ứng dụng có thể demo ngay khi mở */
    private static void seedIfEmpty(AppDao dao) {
        if (dao.countUsers() > 0) return;

        // 1. Tạo duy nhất 1 tài khoản Chủ trọ (admin / 123456) và 3 Khách thuê mẫu
        User landlord = new User(
                "Nguyễn Trần Minh Anh", "0901234567", "123456",
                "chutro@nha6.vn", User.ROLE_LANDLORD,
                "MB", "0901234567", "NGUYEN TRAN MINH ANH"
        );
        landlord.username = "admin";
        int landlordId = (int) dao.insertUser(landlord);
        int tenant1Id = (int) dao.insertUser(new User(
                "Phạm Văn Nam", "0912345678", "123456",
                "nam@gmail.com", User.ROLE_TENANT, "", "", ""
        ));
        int tenant2Id = (int) dao.insertUser(new User(
                "Trần Thị Hoa", "0923456789", "123456",
                "hoa@gmail.com", User.ROLE_TENANT, "", "", ""
        ));
        int tenant3Id = (int) dao.insertUser(new User(
                "Lê Minh Tuấn", "0934567890", "123456",
                "tuan@gmail.com", User.ROLE_TENANT, "", "", ""
        ));

        // 2. Tạo 2 Khu trọ
        int prop1Id = (int) dao.insertProperty(new Property(
                landlordId, "Nhà trọ Minh Anh - Cơ sở 1",
                "123 Cầu Giấy, Hà Nội", 3500, 25000, 150000
        ));
        int prop2Id = (int) dao.insertProperty(new Property(
                landlordId, "Nhà trọ Minh Anh - Cơ sở 2",
                "45 Xuân Thủy, Cầu Giấy, Hà Nội", 3800, 28000, 150000
        ));

        // 3. Tạo 6 Phòng đủ cả 4 trạng thái màu, mỗi phòng 1 ảnh thực tế riêng
        Room room101 = new Room(prop1Id, "P101", 1, 3500000,
                Room.STATUS_OCCUPIED, "Điều hòa (1 - Tốt), Tủ lạnh (1 - Tốt), Giường tủ (1 - Tốt), Bình nóng lạnh (1 - Tốt)");
        room101.assetImagePath = "drawable://sample_room_1";
        int r101 = (int) dao.insertRoom(room101);

        Room room102 = new Room(prop1Id, "P102", 1, 3200000,
                Room.STATUS_OCCUPIED, "Điều hòa (1 - Tốt), Giường (1 - Tốt), Bàn học (1 - Khá)");
        room102.assetImagePath = "drawable://sample_room_2";
        int r102 = (int) dao.insertRoom(room102);

        Room room103 = new Room(prop1Id, "P103", 1, 3000000,
                Room.STATUS_AVAILABLE, "Điều hòa (1 - Mới), Giường (1 - Mới), Tủ quần áo (1 - Mới)");
        room103.assetImagePath = "drawable://sample_room_3";
        dao.insertRoom(room103);

        Room room201 = new Room(prop1Id, "P201", 2, 3800000,
                Room.STATUS_OCCUPIED, "Điều hòa (1 - Tốt), Tủ lạnh (1 - Tốt), Máy giặt chung, Giường (1 - Tốt)");
        room201.assetImagePath = "drawable://sample_room_4";
        int r201 = (int) dao.insertRoom(room201);

        Room room202 = new Room(prop1Id, "P202", 2, 3500000,
                Room.STATUS_DEPOSITED, "Điều hòa (1 - Tốt), Giường (1 - Tốt), Tủ quần áo (1 - Tốt)");
        room202.assetImagePath = "drawable://sample_room_5";
        dao.insertRoom(room202);

        Room room301 = new Room(prop2Id, "P301", 3, 3300000,
                Room.STATUS_MAINTENANCE, "Điều hòa (1 - Đang bảo dưỡng), Giường (1 - Tốt)");
        room301.assetImagePath = "drawable://sample_room_6";
        dao.insertRoom(room301);

        // 4. Tạo 3 Hợp đồng (trong đó P102 sắp hết hạn sau 15 ngày để demo cảnh báo 30 ngày)
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        String todayStr = sdf.format(cal.getTime());

        Calendar cal6MonthsAgo = (Calendar) cal.clone();
        cal6MonthsAgo.add(Calendar.MONTH, -6);
        String startOld = sdf.format(cal6MonthsAgo.getTime());

        Calendar calIn6Months = (Calendar) cal.clone();
        calIn6Months.add(Calendar.MONTH, 6);
        String endLong = sdf.format(calIn6Months.getTime());

        Calendar calIn15Days = (Calendar) cal.clone();
        calIn15Days.add(Calendar.DAY_OF_YEAR, 15);
        String endSoon = sdf.format(calIn15Days.getTime());

        int c1 = (int) dao.insertContract(new Contract(
                r101, "P101", tenant1Id, "Phạm Văn Nam", "0912345678",
                "Nguyễn Văn Hùng (bạn cùng phòng)", "29B1-567.89",
                startOld, endLong, 3500000, 3500000, 150000, Contract.STATUS_ACTIVE
        ));
        int c2 = (int) dao.insertContract(new Contract(
                r102, "P102", tenant2Id, "Trần Thị Hoa", "0923456789",
                "Ở một mình", "30E2-123.45",
                startOld, endSoon, 3200000, 3200000, 150000, Contract.STATUS_ACTIVE
        ));
        int c3 = (int) dao.insertContract(new Contract(
                r201, "P201", tenant3Id, "Lê Minh Tuấn", "0934567890",
                "Ở một mình", "29H1-888.66",
                todayStr, endLong, 3800000, 3800000, 150000, Contract.STATUS_ACTIVE
        ));

        // 5. Tạo chỉ số điện nước & hóa đơn cho 3 tháng gần nhất (phục vụ biểu đồ & đối chiếu)
        int curMonth = cal.get(Calendar.MONTH) + 1;
        int curYear = cal.get(Calendar.YEAR);

        int[][] mOffsets = {{-2, 110, 12}, {-1, 125, 14}, {0, 138, 15}};
        int p101E = 1000, p101W = 80;
        int p102E = 850, p102W = 60;
        int p201E = 1200, p201W = 90;

        for (int i = 0; i < mOffsets.length; i++) {
            Calendar mc = (Calendar) cal.clone();
            mc.add(Calendar.MONTH, mOffsets[i][0]);
            int m = mc.get(Calendar.MONTH) + 1;
            int y = mc.get(Calendar.YEAR);
            String mLabel = String.format(Locale.getDefault(), "%02d/%d", m, y);
            long ts = mc.getTimeInMillis();
            boolean isCurrent = (i == mOffsets.length - 1);

            // P101
            int eUsed1 = mOffsets[i][1];
            int wUsed1 = mOffsets[i][2];
            dao.insertReading(new UtilityReading(r101, m, y, p101E, p101E + eUsed1, p101W, p101W + wUsed1, "", ts));
            double eFee1 = eUsed1 * 3500.0;
            double wFee1 = wUsed1 * 25000.0;
            double tot1 = 3500000 + eFee1 + wFee1 + 150000;
            String qr1 = VietQrHelper.buildQrUrl("MB", "0901234567", "NGUYEN TRAN MINH ANH", tot1, "P101 T" + m + " " + y);
            Invoice inv1 = new Invoice(c1, r101, "P101", tenant1Id, mLabel, 3500000,
                    p101E, p101E + eUsed1, eFee1, p101W, p101W + wUsed1, wFee1,
                    150000, 0, tot1, "", qr1, isCurrent ? Invoice.STATUS_UNPAID : Invoice.STATUS_PAID, ts);
            if (!isCurrent) inv1.paidAt = ts;
            dao.insertInvoice(inv1);
            p101E += eUsed1;
            p101W += wUsed1;

            // P102
            int eUsed2 = mOffsets[i][1] - 15;
            int wUsed2 = mOffsets[i][2] - 2;
            dao.insertReading(new UtilityReading(r102, m, y, p102E, p102E + eUsed2, p102W, p102W + wUsed2, "", ts));
            double eFee2 = eUsed2 * 3500.0;
            double wFee2 = wUsed2 * 25000.0;
            double tot2 = 3200000 + eFee2 + wFee2 + 150000;
            String qr2 = VietQrHelper.buildQrUrl("MB", "0901234567", "NGUYEN TRAN MINH ANH", tot2, "P102 T" + m + " " + y);
            Invoice inv2 = new Invoice(c2, r102, "P102", tenant2Id, mLabel, 3200000,
                    p102E, p102E + eUsed2, eFee2, p102W, p102W + wUsed2, wFee2,
                    150000, 0, tot2, "", qr2, isCurrent ? Invoice.STATUS_UNPAID : Invoice.STATUS_PAID, ts);
            if (!isCurrent) inv2.paidAt = ts;
            dao.insertInvoice(inv2);
            p102E += eUsed2;
            p102W += wUsed2;

            // P201
            int eUsed3 = mOffsets[i][1] + 20;
            int wUsed3 = mOffsets[i][2] + 3;
            dao.insertReading(new UtilityReading(r201, m, y, p201E, p201E + eUsed3, p201W, p201W + wUsed3, "", ts));
            double eFee3 = eUsed3 * 3500.0;
            double wFee3 = wUsed3 * 25000.0;
            double tot3 = 3800000 + eFee3 + wFee3 + 150000;
            String qr3 = VietQrHelper.buildQrUrl("MB", "0901234567", "NGUYEN TRAN MINH ANH", tot3, "P201 T" + m + " " + y);
            Invoice inv3 = new Invoice(c3, r201, "P201", tenant3Id, mLabel, 3800000,
                    p201E, p201E + eUsed3, eFee3, p201W, p201W + wUsed3, wFee3,
                    150000, 0, tot3, "", qr3, Invoice.STATUS_PAID, ts);
            inv3.paidAt = ts;
            dao.insertInvoice(inv3);
            p201E += eUsed3;
            p201W += wUsed3;
        }

        // 6. Tạo 3 Sự cố mẫu đủ 3 trạng thái
        long now = System.currentTimeMillis();
        dao.insertIssue(new Issue(r101, "P101", tenant1Id, "Phạm Văn Nam",
                "Rò rỉ vòi nước bồn rửa", "Vòi nước trong nhà vệ sinh bị nhỏ giọt liên tục.",
                "", Issue.STATUS_IN_PROGRESS, 0, now - 86400000L));
        dao.insertIssue(new Issue(r101, "P101", tenant1Id, "Phạm Văn Nam",
                "Bóng đèn hành lang hỏng", "Đèn ngoài cửa phòng P101 bị chập chờn không sáng.",
                "", Issue.STATUS_COMPLETED, 0, now - 3 * 86400000L));
        dao.insertIssue(new Issue(r102, "P102", tenant2Id, "Trần Thị Hoa",
                "Điều hòa kém mát", "Bật 20 độ nhưng gió yếu, nhờ chủ trọ vệ sinh lưới lọc.",
                "", Issue.STATUS_RECEIVED, 0, now - 43200000L));

        // 7. Tạo 2 Bảng tin mẫu
        dao.insertAnnouncement(new Announcement(prop1Id,
                "Thông báo đóng tiền phòng tháng " + curMonth + "/" + curYear,
                "Kính gửi các bạn sinh viên/người thuê, vui lòng kiểm tra hóa đơn điện nước và thanh toán qua mã VietQR trước ngày 05 hàng tháng.",
                now - 3600000L));
        dao.insertAnnouncement(new Announcement(prop1Id,
                "Lịch bảo trì hệ thống nước & PCCC",
                "Chủ nhật tuần này lúc 08:00 - 10:00 nhà trọ sẽ vệ sinh bể nước và kiểm tra bình chữa cháy. Mong mọi người thông cảm.",
                now - 2 * 86400000L));
    }
}
