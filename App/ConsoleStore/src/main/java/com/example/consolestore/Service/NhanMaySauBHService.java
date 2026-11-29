
package com.example.consolestore.Service;

import com.example.consolestore.Entity.NhanMaySauBH;
import com.example.consolestore.Entity.PhieuBaoHanh;
import com.example.consolestore.Entity.NhanVien;
import com.example.consolestore.Repository.NhanMaySauBHRepository;
import com.example.consolestore.Repository.PhieuBaoHanhRepository;
import com.example.consolestore.Repository.NhanVienRepository;
import com.example.consolestore.Repository.TaiKhoanRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class NhanMaySauBHService {

    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "NHANVIEN", "BAOHANH");

    private final NhanMaySauBHRepository nhanMayRepository;
    private final PhieuBaoHanhRepository baoHanhRepository;
    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public NhanMaySauBHService(
            NhanMaySauBHRepository nhanMayRepository,
            PhieuBaoHanhRepository baoHanhRepository,
            NhanVienRepository nhanVienRepository,
            TaiKhoanRepository taiKhoanRepository) {
        this.nhanMayRepository = nhanMayRepository;
        this.baoHanhRepository = baoHanhRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.taiKhoanRepository = taiKhoanRepository;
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
    public NhanMaySauBH giaoMay(String username, Long maBH) {
        Long maNV = requireStaffEmployeeId(username, true);

        NhanMaySauBH nhanMay = nhanMayRepository.findById(maBH)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy thông tin nhận máy"));

        if (nhanMay.isXacNhanKH()) {
            throw new IllegalArgumentException("Máy đã được khách nhận");
        }

        NhanVien nhanVien = nhanVienRepository.findById(maNV)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy nhân viên"));

        nhanMay.giaoMay(nhanVien);

        return nhanMayRepository.save(nhanMay);
    }

    @Transactional
    public void xacNhanNhanMay(String username, Long maBH) {
        requireStaffEmployeeId(username, false);

        NhanMaySauBH nhanMay = nhanMayRepository.findById(maBH)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy thông tin nhận máy"));

        if (nhanMay.getNgayGiao() == null) {
            throw new IllegalArgumentException("Máy chưa được giao");
        }

        if (nhanMay.isXacNhanKH()) {
            throw new IllegalArgumentException("Khách hàng đã xác nhận nhận máy");
        }

        nhanMay.xacNhanNhanMay();
        nhanMayRepository.save(nhanMay);
    }

    private Long requireStaffEmployeeId(String username, boolean requireEmployee) {
        if (username == null || username.isBlank()) {
            throw new AccessDeniedException("Chưa đăng nhập.");
        }

        TaiKhoanRepository.LoginState state = taiKhoanRepository.loginState(username)
                .orElseThrow(() -> new AccessDeniedException("Không tìm thấy tài khoản."));

        if (!state.isUsable() || !STAFF_ROLES.contains(state.getRole())) {
            throw new AccessDeniedException("Bạn không có quyền thực hiện thao tác bảo hành.");
        }

        if (requireEmployee && state.getEmployeeId() == null) {
            throw new AccessDeniedException("Tài khoản chưa gắn mã nhân viên.");
        }

        return state.getEmployeeId();
    }

    @Transactional(readOnly = true)
    public List<NhanMaySauBH> danhSachDaNhan() {
        return nhanMayRepository.findByXacNhanKHTrue();
    }

    @Transactional(readOnly = true)
    public List<NhanMaySauBH> danhSachChuaNhan() {
        return nhanMayRepository.findByXacNhanKHFalse();
    }

    @Transactional(readOnly = true)
    public NhanMaySauBH chiTiet(Long maBH) {
        return nhanMayRepository.findById(maBH)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy thông tin nhận máy"));
    }
}
