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

    @Column(name = "ngayGiao")
    private LocalDateTime ngayGiao;

    @Column(name = "ngayKhNhan")
    private LocalDateTime ngayKhNhan;

    @Column(name = "xacNhanKH", nullable = false)
    private boolean xacNhanKH = false;

    protected NhanMaySauBH() {}

    public NhanMaySauBH(PhieuBaoHanh phieuBaoHanh) {
        this.phieuBaoHanh = phieuBaoHanh;
        this.ngayGiao = LocalDateTime.now();
        this.xacNhanKH = false;
    }

    public void giaoMay(NhanVien nhanVienGiao) {
        this.nhanVienGiao = nhanVienGiao;
        this.ngayGiao = LocalDateTime.now();
    }

    public void xacNhanNhanMay() {
        this.ngayKhNhan = LocalDateTime.now();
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
