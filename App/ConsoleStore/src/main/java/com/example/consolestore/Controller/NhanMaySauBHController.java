package com.example.consolestore.Controller;

import com.example.consolestore.Service.NhanMaySauBHService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Controller
@RequestMapping("/bao-hanh/nhan-may")
public class NhanMaySauBHController {

    // Định dạng của <input type="datetime-local">
    private static final DateTimeFormatter INPUT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final NhanMaySauBHService service;

    public NhanMaySauBHController(NhanMaySauBHService service) {
        this.service = service;
    }

    @GetMapping
    public String danhSach(
            @RequestParam(defaultValue = "cho-nhan") String trangThai,
            Model model,
            Principal principal
    ) {
        String username = principal != null ? principal.getName() : null;
        if ("da-nhan".equals(trangThai)) {
            model.addAttribute("cases", service.danhSachDaNhan(username));
        } else {
            trangThai = "cho-nhan";
            model.addAttribute("cases", service.danhSachChuaNhan(username));
        }
        model.addAttribute("trangThai", trangThai);
        return "nhan-may-sau-bh";
    }

    @GetMapping("/{maBH}")
    public String chiTiet(
            @PathVariable Long maBH, Model model, Principal principal, RedirectAttributes redirect
    ) {
        try {
            String username = principal != null ? principal.getName() : null;
            var detail = service.chiTiet(username, maBH);
            model.addAttribute("detail", detail);

            // Giá trị mặc định / giới hạn cho ô chọn thời điểm
            model.addAttribute("nowInput", LocalDateTime.now().format(INPUT_FORMAT));
            model.addAttribute("minGiaoInput", format(detail.receipt().getReceivedAt()));
            model.addAttribute("minNhanInput", format(detail.nhanMay().getNgayGiao()));
            return "nhan-may-sau-bh-detail";
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/bao-hanh/nhan-may";
        }
    }

    @PostMapping("/{maBH}/giao")
    public String giaoMay(
            @PathVariable Long maBH,
            @RequestParam(defaultValue = "") String soSerial,
            @RequestParam(defaultValue = "") String soDienThoai,
            @RequestParam(defaultValue = "false") boolean xacNhanThongTin,
            @RequestParam(defaultValue = "") String ngayGiao,
            Principal principal,
            RedirectAttributes redirect
    ) {
        try {
            String username = principal != null ? principal.getName() : null;
            service.giaoMay(
                    username, maBH, soSerial, soDienThoai, xacNhanThongTin,
                    parse(ngayGiao, "Thời điểm giao máy")
            );
            redirect.addFlashAttribute("success", "Đã kiểm tra thông tin và ghi nhận giao máy cho khách hàng.");
        } catch (AccessDeniedException | IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/bao-hanh/nhan-may/" + maBH;
    }

    @PostMapping("/{maBH}/xac-nhan")
    public String xacNhanNhanMay(
            @PathVariable Long maBH,
            @RequestParam(defaultValue = "") String ngayKhNhan,
            @RequestParam(defaultValue = "false") boolean xacNhanNhan,
            Principal principal,
            RedirectAttributes redirect
    ) {
        try {
            String username = principal != null ? principal.getName() : null;
            service.xacNhanNhanMay(
                    username, maBH,
                    parse(ngayKhNhan, "Thời điểm khách nhận máy"),
                    xacNhanNhan
            );
            redirect.addFlashAttribute("success", "Khách hàng đã xác nhận nhận máy.");
        } catch (AccessDeniedException | IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/bao-hanh/nhan-may/" + maBH;
    }

    private static LocalDateTime parse(String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            // Chấp nhận cả yyyy-MM-ddTHH:mm và yyyy-MM-ddTHH:mm:ss
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(label + " không hợp lệ.");
        }
    }

    private static String format(LocalDateTime value) {
        return value == null ? null : value.format(INPUT_FORMAT);
    }
}
