package com.example.consolestore.DTO;

import com.example.consolestore.Entity.NhanMaySauBH;
import com.example.consolestore.Entity.PhieuBaoHanh;
import com.example.consolestore.Repository.PhieuBaoHanhRepository;

public record NhanMaySauBHDetail(
        PhieuBaoHanh receipt,
        NhanMaySauBH nhanMay,
        PhieuBaoHanhRepository.Lookup lookup,
        String staffName
) {
}
