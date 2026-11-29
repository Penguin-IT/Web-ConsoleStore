package com.example.consolestore.Controller;


import com.example.consolestore.Service.NhanMaySauBHService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/bao-hanh/nhan-may")
public class NhanMaySauBHController {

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
        if ("da-nhan".equals(trangThai)) {
            model.addAttribute("cases", service.danhSachDaNhan()
            );
        } else {
            model.addAttribute("cases", service.danhSachChuaNhan()
            );
        }
        model.addAttribute("trangThai", trangThai);
        return "nhan-may-sau-bh";
    }

    @GetMapping("/{maBH}")
    public String chiTiet(
            @PathVariable Long maBH, Model model, Principal principal
    ) {
        var detail = service.chiTiet(maBH);
        model.addAttribute("detail", detail);
        return "nhan-may-sau-bh-detail";
    }

    @PostMapping("/{maBH}/giao")
    public String giaoMay(
            @PathVariable Long maBH, Principal principal, RedirectAttributes redirect
    ) {
        try {
            service.giaoMay(principal.getName(), maBH);
            redirect.addFlashAttribute("success", "Đã ghi nhận giao máy.");

        } catch (AccessDeniedException | IllegalArgumentException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/bao-hanh/nhan-may/" + maBH;
    }

    @PostMapping("/{maBH}/xac-nhan")
    public String xacNhanNhanMay(@PathVariable Long maBH, Principal principal,
                                 RedirectAttributes redirect
    ) {
        try {
            service.xacNhanNhanMay(principal.getName(), maBH);
            redirect.addFlashAttribute("success", "Khách hàng đã xác nhận nhận máy."
            );

        } catch (AccessDeniedException | IllegalArgumentException exception) {
            redirect.addFlashAttribute(
                    "error",
                    exception.getMessage()
            );
        }
        return "redirect:/bao-hanh/nhan-may/" + maBH;
    }
}
