package com.example.btl;

import com.example.btl.util.FormatUtils;
import com.example.btl.util.ValidationUtils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ValidationAndFormatTest {

    @Test
    public void validateVietnameseFullName_validAndInvalidCases() {
        assertNull(ValidationUtils.validateVietnameseFullName("Nguyễn Văn An"));
        assertNull(ValidationUtils.validateVietnameseFullName("Trần Thị Hoa"));
        assertNotNull(ValidationUtils.validateVietnameseFullName("Nguyen Van An")); // thiếu dấu
        assertNotNull(ValidationUtils.validateVietnameseFullName("nguyễn văn an")); // không viết hoa chữ đầu
        assertNotNull(ValidationUtils.validateVietnameseFullName("Nguyễn")); // chỉ 1 từ
        assertNotNull(ValidationUtils.validateVietnameseFullName("Nguyễn Văn 123")); // chứa số
    }

    @Test
    public void validatePhone_validAndInvalidCases() {
        assertNull(ValidationUtils.validatePhone("0912345678"));
        assertNull(ValidationUtils.validatePhone("01234567890"));
        assertNotNull(ValidationUtils.validatePhone("091234567")); // 9 số
        assertNotNull(ValidationUtils.validatePhone("091234567890")); // 12 số
        assertNotNull(ValidationUtils.validatePhone("09123abc78"));
    }

    @Test
    public void validateUsernameAndPassword_validAndInvalidCases() {
        assertNull(ValidationUtils.validateUsername("khach_01"));
        assertNotNull(ValidationUtils.validateUsername("ab")); // quá ngắn
        assertNotNull(ValidationUtils.validateUsername("nguyễn an")); // có dấu / khoảng trắng

        assertNull(ValidationUtils.validatePassword("123456"));
        assertNull(ValidationUtils.validatePassword("12345678"));
        assertNotNull(ValidationUtils.validatePassword("12345")); // < 6 chữ số
        assertNotNull(ValidationUtils.validatePassword("abc123")); // chứa chữ cái
    }

    @Test
    public void validateDateRange_validAndInvalidCases() {
        assertNull(ValidationUtils.validateDateRange("2026-01-01", "2026-07-01"));
        assertNull(ValidationUtils.validateDateRange("2026-06-15", "2026-06-15"));
        assertNotNull(ValidationUtils.validateDateRange("2026-07-01", "2026-06-01")); // end < start
        assertNotNull(ValidationUtils.validateDateRange("2026-02-30", "2026-08-01")); // ngày không tồn tại
        assertNotNull(ValidationUtils.validateDateRange("01-01-2026", "2026-08-01")); // sai định dạng
    }

    @Test
    public void contractTermCompletion_pastAndFutureDates() {
        assertTrue(FormatUtils.isContractTermCompleted("2020-01-01"));
        assertFalse(FormatUtils.isContractTermCompleted("2099-12-31"));
        assertTrue(FormatUtils.daysUntil("2099-12-31") > 0);
        assertTrue(FormatUtils.daysUntil("2020-01-01") < 0);
    }
}
