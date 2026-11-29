
package com.example.consolestore.Repository;

import com.example.consolestore.Entity.NhanMaySauBH;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface NhanMaySauBHRepository
        extends JpaRepository<NhanMaySauBH, Long> {

    // Tìm thông tin nhận máy theo mã phiếu bảo hành
    Optional<NhanMaySauBH> findById(Long maBH);

    boolean existsById(Long maBH);

    // Danh sách máy khách đã xác nhận nhận
    List<NhanMaySauBH> findByXacNhanKHTrue();

    // Danh sách máy chưa được khách xác nhận nhận
    List<NhanMaySauBH> findByXacNhanKHFalse();

    List<NhanMaySauBH> findByNhanVienGiao_Id(Long maNV);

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
