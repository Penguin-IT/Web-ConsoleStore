package com.example.consolestore.Service;

import com.example.consolestore.Config.SecurityConfig;
import com.example.consolestore.Entity.NhanMaySauBH;
import com.example.consolestore.Entity.NhanVien;
import com.example.consolestore.Entity.PhieuBaoHanh;
import com.example.consolestore.Entity.SerialMay;
import com.example.consolestore.Repository.NhanMaySauBHRepository;
import com.example.consolestore.Repository.NhanVienRepository;
import com.example.consolestore.Repository.PhieuBaoHanhRepository;
import com.example.consolestore.Repository.SerialMayRepository;
import com.example.consolestore.Repository.TaiKhoanRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NhanMaySauBHServiceTest {

    @Mock
    private NhanMaySauBHRepository nhanMayRepository;
    @Mock
    private PhieuBaoHanhRepository baoHanhRepository;
    @Mock
    private NhanVienRepository nhanVienRepository;
    @Mock
    private TaiKhoanRepository taiKhoanRepository;
    @Mock
    private SerialMayRepository serialMayRepository;

    private NhanMaySauBHService service;

    @BeforeEach
    void setUp() {
        service = new NhanMaySauBHService(
                nhanMayRepository,
                baoHanhRepository,
                nhanVienRepository,
                taiKhoanRepository,
                serialMayRepository
        );
    }

    @Test
    void allowedPagesIncludesWarrantyHandoverForAdminAndStaff() {
        assertTrue(SecurityConfig.allowedPages("ADMIN").contains("warranty-handover"));
        assertTrue(SecurityConfig.allowedPages("NHANVIEN").contains("warranty-handover"));
        assertTrue(SecurityConfig.allowedPages("BAOHANH").contains("warranty-handover"));
        assertFalse(SecurityConfig.allowedPages("KHACHHANG").contains("warranty-handover"));
    }

    @Test
    void giaoMaySucceedsForStaffWhenInfoMatchesAndConfirmed() {
        TaiKhoanRepository.LoginState staffState = loginState("NHANVIEN", 2L, null);
        when(taiKhoanRepository.loginState("nv02")).thenReturn(Optional.of(staffState));

        PhieuBaoHanh phieu = mock(PhieuBaoHanh.class);
        when(phieu.getStatus()).thenReturn("HOAN_TAT");
        when(phieu.getSerialId()).thenReturn(10L);
        when(baoHanhRepository.findById(1L)).thenReturn(Optional.of(phieu));

        SerialMay serial = mock(SerialMay.class);
        when(serial.getNumber()).thenReturn("PS5-001");
        when(serialMayRepository.findById(10L)).thenReturn(Optional.of(serial));

        PhieuBaoHanhRepository.Lookup lookup = mock(PhieuBaoHanhRepository.Lookup.class);
        when(lookup.getPhone()).thenReturn("0901234567");
        when(baoHanhRepository.lookup("PS5-001")).thenReturn(Optional.of(lookup));

        NhanMaySauBH nhanMay = new NhanMaySauBH(phieu);
        when(nhanMayRepository.findById(1L)).thenReturn(Optional.of(nhanMay));

        NhanVien nv = new NhanVien("Nguyen Van A", "0909999999", "a@test.com", "HCM", "Nhan vien");
        when(nhanVienRepository.findById(2L)).thenReturn(Optional.of(nv));
        when(nhanMayRepository.save(any(NhanMaySauBH.class))).thenAnswer(inv -> inv.getArgument(0));

        NhanMaySauBH saved = service.giaoMay("nv02", 1L, "ps5-001", "0901 234 567", true);

        assertNotNull(saved.getNgayGiao());
        assertEquals(nv, saved.getNhanVienGiao());
        assertFalse(saved.isXacNhanKH());
    }

    @Test
    void giaoMaySucceedsForAdminWithoutEmployeeId() {
        TaiKhoanRepository.LoginState adminState = loginState("ADMIN", null, null);
        when(taiKhoanRepository.loginState("admin")).thenReturn(Optional.of(adminState));

        PhieuBaoHanh phieu = mock(PhieuBaoHanh.class);
        when(phieu.getStatus()).thenReturn("HOAN_TAT");
        when(phieu.getSerialId()).thenReturn(10L);
        when(baoHanhRepository.findById(1L)).thenReturn(Optional.of(phieu));

        SerialMay serial = mock(SerialMay.class);
        when(serial.getNumber()).thenReturn("PS5-001");
        when(serialMayRepository.findById(10L)).thenReturn(Optional.of(serial));
        when(baoHanhRepository.lookup("PS5-001")).thenReturn(Optional.empty());

        when(nhanMayRepository.findById(1L)).thenReturn(Optional.empty());
        when(nhanMayRepository.save(any(NhanMaySauBH.class))).thenAnswer(inv -> inv.getArgument(0));

        NhanMaySauBH saved = service.giaoMay("admin", 1L, "PS5-001", "", true);

        assertNotNull(saved.getNgayGiao());
        assertNull(saved.getNhanVienGiao());
    }

    @Test
    void giaoMayRejectsWhenConfirmationMissingOrInfoMismatched() {
        TaiKhoanRepository.LoginState adminState = loginState("ADMIN", 1L, null);
        when(taiKhoanRepository.loginState("admin")).thenReturn(Optional.of(adminState));

        assertThrows(IllegalArgumentException.class,
                () -> service.giaoMay("admin", 1L, "PS5-001", "0901234567", false));

        PhieuBaoHanh phieu = mock(PhieuBaoHanh.class);
        when(phieu.getStatus()).thenReturn("HOAN_TAT");
        when(phieu.getSerialId()).thenReturn(10L);
        when(baoHanhRepository.findById(1L)).thenReturn(Optional.of(phieu));

        SerialMay serial = mock(SerialMay.class);
        when(serial.getNumber()).thenReturn("PS5-001");
        when(serialMayRepository.findById(10L)).thenReturn(Optional.of(serial));

        assertThrows(IllegalArgumentException.class,
                () -> service.giaoMay("admin", 1L, "WRONG-SERIAL", "0901234567", true));

        PhieuBaoHanhRepository.Lookup lookup = mock(PhieuBaoHanhRepository.Lookup.class);
        when(lookup.getPhone()).thenReturn("0901234567");
        when(baoHanhRepository.lookup("PS5-001")).thenReturn(Optional.of(lookup));

        assertThrows(IllegalArgumentException.class,
                () -> service.giaoMay("admin", 1L, "PS5-001", "0999999999", true));
    }

    @Test
    void giaoMayRejectsUnauthorizedRole() {
        TaiKhoanRepository.LoginState customerState = loginState("KHACHHANG", null, 5L);
        when(taiKhoanRepository.loginState("kh01")).thenReturn(Optional.of(customerState));

        assertThrows(AccessDeniedException.class,
                () -> service.giaoMay("kh01", 1L, "PS5-001", "0901234567", true));
    }

    @Test
    void xacNhanNhanMayRequiresDeliveryFirst() {
        TaiKhoanRepository.LoginState staffState = loginState("NHANVIEN", 2L, null);
        when(taiKhoanRepository.loginState("nv02")).thenReturn(Optional.of(staffState));

        PhieuBaoHanh phieu = mock(PhieuBaoHanh.class);
        NhanMaySauBH undelivered = new NhanMaySauBH(phieu);
        when(nhanMayRepository.findById(1L)).thenReturn(Optional.of(undelivered));

        assertThrows(IllegalArgumentException.class, () -> service.xacNhanNhanMay("nv02", 1L));

        undelivered.giaoMay(null);
        service.xacNhanNhanMay("nv02", 1L);

        assertTrue(undelivered.isXacNhanKH());
        assertNotNull(undelivered.getNgayKhNhan());
        verify(nhanMayRepository).save(undelivered);
    }

    @Test
    void xacNhanNhanMayAcceptsBackdatedTimeAndValidatesRange() {
        TaiKhoanRepository.LoginState staffState = loginState("NHANVIEN", 2L, null);
        when(taiKhoanRepository.loginState("nv02")).thenReturn(Optional.of(staffState));

        PhieuBaoHanh phieu = mock(PhieuBaoHanh.class);
        NhanMaySauBH nhanMay = new NhanMaySauBH(phieu);
        LocalDateTime ngayGiao = LocalDateTime.now().minusDays(3).withSecond(30);
        nhanMay.giaoMay(null, ngayGiao);
        when(nhanMayRepository.findById(1L)).thenReturn(Optional.of(nhanMay));

        // Chưa tích xác nhận
        assertThrows(IllegalArgumentException.class,
                () -> service.xacNhanNhanMay("nv02", 1L, LocalDateTime.now(), false));
        // Không chọn thời điểm
        assertThrows(IllegalArgumentException.class,
                () -> service.xacNhanNhanMay("nv02", 1L, null, true));
        // Trước ngày giao
        assertThrows(IllegalArgumentException.class,
                () -> service.xacNhanNhanMay("nv02", 1L, ngayGiao.minusHours(1), true));
        // Ở tương lai
        assertThrows(IllegalArgumentException.class,
                () -> service.xacNhanNhanMay("nv02", 1L, LocalDateTime.now().plusDays(1), true));
        assertFalse(nhanMay.isXacNhanKH());

        // Nhập bù: cùng phút với lúc giao (bỏ giây) vẫn hợp lệ
        LocalDateTime ngayNhanBu = ngayGiao.withSecond(0).withNano(0);
        service.xacNhanNhanMay("nv02", 1L, ngayNhanBu, true);

        assertTrue(nhanMay.isXacNhanKH());
        assertEquals(ngayNhanBu, nhanMay.getNgayKhNhan());

        // Đã xác nhận rồi thì không cho ghi đè
        assertThrows(IllegalArgumentException.class,
                () -> service.xacNhanNhanMay("nv02", 1L, LocalDateTime.now(), true));
        assertEquals(ngayNhanBu, nhanMay.getNgayKhNhan());
    }

    @Test
    void giaoMayAcceptsBackdatedTimeButNotBeforeReceivedOrFuture() {
        TaiKhoanRepository.LoginState adminState = loginState("ADMIN", null, null);
        when(taiKhoanRepository.loginState("admin")).thenReturn(Optional.of(adminState));

        LocalDateTime ngayTiepNhan = LocalDateTime.now().minusDays(10);
        PhieuBaoHanh phieu = mock(PhieuBaoHanh.class);
        when(phieu.getStatus()).thenReturn("HOAN_TAT");
        when(phieu.getReceivedAt()).thenReturn(ngayTiepNhan);
        lenient().when(phieu.getSerialId()).thenReturn(10L);
        when(baoHanhRepository.findById(1L)).thenReturn(Optional.of(phieu));

        assertThrows(IllegalArgumentException.class,
                () -> service.giaoMay("admin", 1L, "PS5-001", "", true, ngayTiepNhan.minusDays(1)));
        assertThrows(IllegalArgumentException.class,
                () -> service.giaoMay("admin", 1L, "PS5-001", "", true, LocalDateTime.now().plusHours(2)));

        SerialMay serial = mock(SerialMay.class);
        when(serial.getNumber()).thenReturn("PS5-001");
        when(serialMayRepository.findById(10L)).thenReturn(Optional.of(serial));
        when(baoHanhRepository.lookup("PS5-001")).thenReturn(Optional.empty());
        when(nhanMayRepository.findById(1L)).thenReturn(Optional.empty());
        when(nhanMayRepository.save(any(NhanMaySauBH.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime ngayGiaoBu = LocalDateTime.now().minusDays(2).withSecond(0).withNano(0);
        NhanMaySauBH saved = service.giaoMay("admin", 1L, "PS5-001", "", true, ngayGiaoBu);

        assertEquals(ngayGiaoBu, saved.getNgayGiao());
    }

    private static TaiKhoanRepository.LoginState loginState(String role, Long employeeId, Long customerId) {
        return new TaiKhoanRepository.LoginState() {
            @Override public Long getAccountId() { return 1L; }
            @Override public String getRole() { return role; }
            @Override public Boolean getLocked() { return false; }
            @Override public Long getEmployeeId() { return employeeId; }
            @Override public Long getCustomerId() { return customerId; }
            @Override public Boolean getRetired() { return false; }
        };
    }
}
