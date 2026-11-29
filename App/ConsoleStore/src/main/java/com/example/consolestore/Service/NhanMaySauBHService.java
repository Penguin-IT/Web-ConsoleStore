package com.example.consolestore.Service;

import com.example.consolestore.DTO.NhanMaySauBHDetail;
import com.example.consolestore.Entity.NhanMaySauBH;
import com.example.consolestore.Entity.NhanVien;
import com.example.consolestore.Entity.PhieuBaoHanh;
import com.example.consolestore.Entity.SerialMay;
import com.example.consolestore.Repository.NhanMaySauBHRepository;
import com.example.consolestore.Repository.NhanVienRepository;
import com.example.consolestore.Repository.PhieuBaoHanhRepository;
import com.example.consolestore.Repository.SerialMayRepository;
import com.example.consolestore.Repository.TaiKhoanRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
public class NhanMaySauBHService {

    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "NHANVIEN", "BAOHANH");

    private final NhanMaySauBHRepository nhanMayRepository;
    private final PhieuBaoHanhRepository baoHanhRepository;
    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final SerialMayRepository serialMayRepository;

    public NhanMaySauBHService(
            NhanMaySauBHRepository nhanMayRepository,
            PhieuBaoHanhRepository baoHanhRepository,
            NhanVienRepository nhanVienRepository,
            TaiKhoanRepository taiKhoanRepository,
            SerialMayRepository serialMayRepository) {
        this.nhanMayRepository = nhanMayRepository;
        this.baoHanhRepository = baoHanhRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.taiKhoanRepository = taiKhoanRepository;
        this.serialMayRepository = serialMayRepository;
    }

    @Transactional
    public NhanMaySauBH taoThongTinNhanMay(Long maBH) {
        PhieuBaoHanh phieu = baoHanhRepository.findById(maBH)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy phiếu bảo hành"));

        if (!"HOAN_TAT".equals(phieu.getStatus())) {
            throw new IllegalArgumentException(
                    "Phiếu bảo hành chưa hoàn tất");
        }

        if (nhanMayRepository.existsById(maBH)) {
            throw new IllegalArgumentException(
                    "Phiếu bảo hành đã có thông tin nhận máy");
        }

        NhanMaySauBH nhanMay = new NhanMaySauBH(phieu);
        return nhanMayRepository.save(nhanMay);
    }

    @Transactional
    public NhanMaySauBH giaoMay(
            String username,
            Long maBH,
            String soSerial,
            String soDienThoai,
            boolean xacNhanThongTin) {
        return giaoMay(username, maBH, soSerial, soDienThoai, xacNhanThongTin, null);
    }

    @Transactional
    public NhanMaySauBH giaoMay(
            String username,
            Long maBH,
            String soSerial,
            String soDienThoai,
            boolean xacNhanThongTin,
            LocalDateTime thoiDiemGiao) {
        TaiKhoanRepository.LoginState state = requireStaff(username);

        if (!xacNhanThongTin) {
            throw new IllegalArgumentException(
                    "Vui lòng xác nhận đã kiểm tra đúng thông tin khách hàng và thiết bị trước khi giao máy.");
        }

        PhieuBaoHanh phieu = baoHanhRepository.findById(maBH)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy phiếu bảo hành"));

        if (!"HOAN_TAT".equals(phieu.getStatus())) {
            throw new IllegalArgumentException(
                    "Phiếu bảo hành chưa hoàn tất, chưa thể giao máy cho khách.");
        }

        LocalDateTime ngayGiao = thoiDiemGiao != null ? thoiDiemGiao : LocalDateTime.now();
        ensureNotFuture(ngayGiao, "Thời điểm giao máy");
        if (phieu.getReceivedAt() != null
                && ngayGiao.isBefore(phieu.getReceivedAt().truncatedTo(ChronoUnit.MINUTES))) {
            throw new IllegalArgumentException(
                    "Thời điểm giao máy không được trước ngày tiếp nhận bảo hành.");
        }

        SerialMay serial = serialMayRepository.findById(phieu.getSerialId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy thông tin serial của phiếu bảo hành."));

        String expectedSerial = normalize(serial.getNumber());
        String actualSerial = normalize(soSerial);
        if (actualSerial.isEmpty() || !expectedSerial.equalsIgnoreCase(actualSerial)) {
            throw new IllegalArgumentException(
                    "Số serial đối chiếu không khớp với phiếu bảo hành.");
        }

        PhieuBaoHanhRepository.Lookup lookup = baoHanhRepository.lookup(serial.getNumber())
                .orElse(null);

        if (lookup != null && lookup.getPhone() != null && !lookup.getPhone().isBlank()) {
            String expectedPhone = normalizePhone(lookup.getPhone());
            String actualPhone = normalizePhone(soDienThoai);
            if (actualPhone.isEmpty() || !expectedPhone.equals(actualPhone)) {
                throw new IllegalArgumentException(
                        "Số điện thoại khách hàng không khớp với thông tin trên phiếu bảo hành.");
            }
        }

        NhanMaySauBH nhanMay = nhanMayRepository.findById(maBH)
                .orElseGet(() -> nhanMayRepository.save(new NhanMaySauBH(phieu)));

        if (nhanMay.isXacNhanKH()) {
            throw new IllegalArgumentException("Máy đã được khách xác nhận nhận trước đó.");
        }

        if (nhanMay.getNgayGiao() != null) {
            throw new IllegalArgumentException("Máy đã được ghi nhận giao trước đó.");
        }

        NhanVien nhanVien = null;
        if (state.getEmployeeId() != null) {
            nhanVien = nhanVienRepository.findById(state.getEmployeeId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Không tìm thấy thông tin nhân viên giao máy."));
        } else if (!"ADMIN".equals(state.getRole())) {
            throw new AccessDeniedException("Tài khoản chưa gắn mã nhân viên.");
        }

        nhanMay.giaoMay(nhanVien, ngayGiao);

        return nhanMayRepository.save(nhanMay);
    }

    @Transactional
    public void xacNhanNhanMay(String username, Long maBH) {
        xacNhanNhanMay(username, maBH, LocalDateTime.now(), true);
    }

    @Transactional
    public void xacNhanNhanMay(
            String username,
            Long maBH,
            LocalDateTime thoiDiemNhan,
            boolean daXacNhan) {
        requireStaff(username);

        if (!daXacNhan) {
            throw new IllegalArgumentException(
                    "Vui lòng tích xác nhận khách hàng đã kiểm tra và nhận lại máy.");
        }

        if (thoiDiemNhan == null) {
            throw new IllegalArgumentException("Vui lòng chọn thời điểm khách nhận máy.");
        }

        NhanMaySauBH nhanMay = nhanMayRepository.findById(maBH)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy thông tin giao nhận máy."));

        if (nhanMay.getNgayGiao() == null) {
            throw new IllegalArgumentException("Máy chưa được ghi nhận giao cho khách.");
        }

        if (nhanMay.isXacNhanKH()) {
            throw new IllegalArgumentException("Khách hàng đã xác nhận nhận máy.");
        }

        ensureNotFuture(thoiDiemNhan, "Thời điểm khách nhận máy");
        if (thoiDiemNhan.isBefore(nhanMay.getNgayGiao().truncatedTo(ChronoUnit.MINUTES))) {
            throw new IllegalArgumentException(
                    "Thời điểm khách nhận máy không được trước thời điểm giao máy.");
        }

        nhanMay.xacNhanNhanMay(thoiDiemNhan);
        nhanMayRepository.save(nhanMay);
    }

    private static void ensureNotFuture(LocalDateTime value, String label) {
        // Cho phép lệch 1 phút giữa đồng hồ trình duyệt và máy chủ
        if (value.isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw new IllegalArgumentException(label + " không được ở tương lai.");
        }
    }

    @Transactional(readOnly = true)
    public List<NhanMaySauBHRepository.HandoverRow> danhSachDaNhan(String username) {
        requireStaff(username);
        return nhanMayRepository.findHandoverCases(true);
    }

    @Transactional(readOnly = true)
    public List<NhanMaySauBHRepository.HandoverRow> danhSachChuaNhan(String username) {
        requireStaff(username);
        return nhanMayRepository.findHandoverCases(false);
    }

    @Transactional(readOnly = true)
    public NhanMaySauBHDetail chiTiet(String username, Long maBH) {
        requireStaff(username);

        PhieuBaoHanh phieu = baoHanhRepository.findById(maBH)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy phiếu bảo hành."));

        if (!"HOAN_TAT".equals(phieu.getStatus())) {
            throw new IllegalArgumentException("Phiếu bảo hành chưa hoàn tất, chưa thể giao máy.");
        }

        NhanMaySauBH nhanMay = nhanMayRepository.findDetailById(maBH)
                .orElseGet(() -> new NhanMaySauBH(phieu));

        PhieuBaoHanhRepository.Lookup lookup = serialMayRepository.findById(phieu.getSerialId())
                .flatMap(serial -> baoHanhRepository.lookup(serial.getNumber()))
                .orElse(null);

        String staffName = nhanMay.getNhanVienGiao() != null
                ? nhanMay.getNhanVienGiao().getFullName()
                : (nhanMay.getNgayGiao() != null ? "Quản trị viên" : null);

        return new NhanMaySauBHDetail(phieu, nhanMay, lookup, staffName);
    }

    private TaiKhoanRepository.LoginState requireStaff(String username) {
        if (username == null || username.isBlank()) {
            throw new AccessDeniedException("Chưa đăng nhập.");
        }

        TaiKhoanRepository.LoginState state = taiKhoanRepository.loginState(username)
                .orElseThrow(() -> new AccessDeniedException("Không tìm thấy tài khoản."));

        if (!state.isUsable() || !STAFF_ROLES.contains(state.getRole())) {
            throw new AccessDeniedException("Chỉ nhân viên hoặc quản trị viên mới có quyền giao nhận máy sau bảo hành.");
        }

        return state;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static String normalizePhone(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").trim();
    }
}
