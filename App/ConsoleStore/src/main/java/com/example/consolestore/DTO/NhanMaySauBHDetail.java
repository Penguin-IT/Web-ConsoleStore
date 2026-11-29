
package com.example.consolestore.DTO;

import com.example.consolestore.Entity.NhanMaySauBH;
import com.example.consolestore.Entity.PhieuBaoHanh;

public record NhanMaySauBHDetail(
        PhieuBaoHanh receipt,
        NhanMaySauBH nhanMay
) {
}
