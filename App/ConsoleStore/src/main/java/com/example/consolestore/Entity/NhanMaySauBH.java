package com.example.consolestore.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "NhanMaySauBH")
public class NhanMaySauBH {

    @Id
    @Column(name = "maBH")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "maBH")
    private PhieuBaoHanh phieuBaoHanh;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "maNVGiao")
    private NhanVien nhanVienGiao;

    @Column(name = "ngayGiao", columnDefinition = "datetime")
    private LocalDateTime ngayGiao;

    @Column(name = "ngayKhNhan", columnDefinition = "datetime")
    private LocalDateTime ngayKhNhan;

    @Column(name = "xacNhanKH", nullable = false)
    private boolean xacNhanKH = false;

    protected NhanMaySauBH() {}

    public NhanMaySauBH(PhieuBaoHanh phieuBaoHanh) {
        this.phieuBaoHanh = phieuBaoHanh;
        this.ngayGiao = null;
        this.xacNhanKH = false;
    }

    public void giaoMay(NhanVien nhanVienGiao) {
        giaoMay(nhanVienGiao, null);
    }

    public void giaoMay(NhanVien nhanVienGiao, LocalDateTime thoiDiemGiao) {
        this.nhanVienGiao = nhanVienGiao;
        this.ngayGiao = thoiDiemGiao != null ? thoiDiemGiao : LocalDateTime.now();
    }

    public void xacNhanNhanMay() {
        xacNhanNhanMay(null);
    }

    public void xacNhanNhanMay(LocalDateTime thoiDiemNhan) {
        this.ngayKhNhan = thoiDiemNhan != null ? thoiDiemNhan : LocalDateTime.now();
        this.xacNhanKH = true;
    }

    public Long getId() {
        return id;
    }

    public PhieuBaoHanh getPhieuBaoHanh() {
        return phieuBaoHanh;
    }

    public NhanVien getNhanVienGiao() {
        return nhanVienGiao;
    }

    public LocalDateTime getNgayGiao() {
        return ngayGiao;
    }

    public LocalDateTime getNgayKhNhan() {
        return ngayKhNhan;
    }

    public boolean isXacNhanKH() {
        return xacNhanKH;
    }

    public void setNhanVienGiao(NhanVien nhanVienGiao) {
        this.nhanVienGiao = nhanVienGiao;
    }
}
