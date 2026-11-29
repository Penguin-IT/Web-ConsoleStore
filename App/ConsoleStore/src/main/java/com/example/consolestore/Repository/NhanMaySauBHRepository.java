
package com.example.consolestore.Repository;

import com.example.consolestore.Entity.NhanMaySauBH;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.*;

public interface NhanMaySauBHRepository
        extends JpaRepository<NhanMaySauBH, Long> {

    interface HandoverRow {
        Long getMaBH();

        String getTenSanPham();

        String getSerial();

        String getTenKhachHang();

        String getSoDienThoai();

        String getTenNhanVienGiao();

        LocalDateTime getNgayGiao();

        LocalDateTime getNgayKhNhan();

        Boolean getXacNhanKH();
    }

    // Tìm thông tin nhận máy theo mã phiếu bảo hành
    Optional<NhanMaySauBH> findById(Long maBH);

    @Query("""
        select n
        from NhanMaySauBH n
        left join fetch n.nhanVienGiao
        join fetch n.phieuBaoHanh
        where n.id = :maBH
        """)
    Optional<NhanMaySauBH> findDetailById(@Param("maBH") Long maBH);

    boolean existsById(Long maBH);

    // Danh sách máy khách đã xác nhận nhận
    List<NhanMaySauBH> findByXacNhanKHTrue();

    // Danh sách máy chưa được khách xác nhận nhận
    List<NhanMaySauBH> findByXacNhanKHFalse();

    List<NhanMaySauBH> findByNhanVienGiao_Id(Long maNV);

    @Query(
            value = """
                SELECT
                    b.maBH AS maBH,
                    p.tenSP AS tenSanPham,
                    s.soSerial AS serial,
                    sale.customerName AS tenKhachHang,
                    sale.phone AS soDienThoai,
                    nv.hoTen AS tenNhanVienGiao,
                    n.ngayGiao AS ngayGiao,
                    n.ngayKhNhan AS ngayKhNhan,
                    CAST(COALESCE(n.xacNhanKH, 0) AS BIT) AS xacNhanKH
                FROM PhieuBaoHanh b
                JOIN SerialMay s ON s.maSerial = b.maSerial
                JOIN SanPham p ON p.maSP = s.maSP
                LEFT JOIN NhanMaySauBH n ON n.maBH = b.maBH
                LEFT JOIN NhanVien nv ON nv.maNV = n.maNVGiao
                OUTER APPLY (
                    SELECT TOP (1)
                        COALESCE(k.hoTen, h.tenNguoiNhan) AS customerName,
                        COALESCE(k.soDienThoai, h.soDienThoaiNhan) AS phone
                    FROM ChiTietHoaDon c
                    JOIN HoaDon h ON h.maHD = c.maHD
                    LEFT JOIN KhachHang k ON k.maKH = h.maKH
                    WHERE c.maSerial = s.maSerial
                      AND h.trangThai <> N'HUY'
                    ORDER BY h.ngayLap, h.maHD
                ) sale
                WHERE b.trangThai = N'HOAN_TAT'
                  AND COALESCE(n.xacNhanKH, 0) = :received
                ORDER BY
                    CASE WHEN n.ngayGiao IS NULL THEN 0 ELSE 1 END,
                    b.maBH DESC
                """,
            nativeQuery = true
    )
    List<HandoverRow> findHandoverCases(@Param("received") boolean received);

    // Xác nhận khách đã nhận máy
    @Modifying
    @Query("""
        update NhanMaySauBH n
        set n.xacNhanKH = true,
            n.ngayKhNhan = CURRENT_TIMESTAMP
        where n.id = :maBH
          and n.xacNhanKH = false
        """)
    int confirmReceived(@Param("maBH") Long maBH);
}
