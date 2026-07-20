package com.dailyping.controller;

import com.dailyping.model.Checkin;
import com.dailyping.model.Family;
import com.dailyping.model.Parent;
import com.dailyping.service.CheckinService;
import com.dailyping.service.FamilyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * 父母端：扫码打卡页面（无需登录，token识别身份）。
 */
@Controller
@RequestMapping("/checkin")
public class CheckinController {

    private final FamilyService familyService;
    private final CheckinService checkinService;

    public CheckinController(FamilyService familyService, CheckinService checkinService) {
        this.familyService = familyService;
        this.checkinService = checkinService;
    }

    /**
     * 扫码进入打卡页。
     * 如果带 ?edit=1 则强制显示表单（用于「重新报」）。
     */
    @GetMapping("/{token}")
    public String checkinForm(@PathVariable String token,
            @RequestParam(required = false) String edit,
            Model model) {
        Optional<Parent> parentOpt = familyService.findParentByToken(token);
        if (parentOpt.isEmpty()) {
            model.addAttribute("error", "二维码无效或已失效，请联系子女重新生成。");
            return "checkin-error";
        }
        Parent parent = parentOpt.get();
        Family family = parent.getFamily();

        model.addAttribute("parent", parent);
        model.addAttribute("family", family);
        model.addAttribute("streak", familyService.calcStreakDays(parent.getId()));

        Optional<Checkin> today = checkinService.findTodayCheckin(parent.getId());
        // edit=1 时强制显示表单（覆盖今日打卡）
        if (!"1".equals(edit)) {
            today.ifPresent(c -> model.addAttribute("todayCheckin", c));
        } else {
            // 编辑模式：把已有内容预填进表单
            today.ifPresent(c -> model.addAttribute("editCheckin", c));
        }
        return "checkin";
    }

    /** 提交打卡：若今日已存在则覆盖（父母选错可重新报） */
    @PostMapping("/{token}")
    public String submitCheckin(@PathVariable String token,
            @RequestParam String meal,
            @RequestParam String mood,
            @RequestParam(required = false) String note,
            RedirectAttributes ra) {
        Optional<Parent> parentOpt = familyService.findParentByToken(token);
        if (parentOpt.isEmpty()) {
            ra.addFlashAttribute("error", "二维码无效");
            return "redirect:/checkin/" + token;
        }
        Parent parent = parentOpt.get();

        if (meal == null || meal.isBlank() || mood == null || mood.isBlank()) {
            ra.addFlashAttribute("error", "请选择「吃了什么」和「感觉怎么样」");
            return "redirect:/checkin/" + token;
        }

        checkinService.submitCheckin(parent, meal, mood, note, false);
        ra.addFlashAttribute("success", true);
        return "redirect:/checkin/" + token;
    }
}
