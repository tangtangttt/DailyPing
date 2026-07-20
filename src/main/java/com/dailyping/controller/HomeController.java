package com.dailyping.controller;

import com.dailyping.model.Checkin;
import com.dailyping.model.Family;
import com.dailyping.model.Parent;
import com.dailyping.service.CheckinService;
import com.dailyping.service.FamilyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 首页 / 家庭创建 / 子女端日报页。
 */
@Controller
public class HomeController {

    private final FamilyService familyService;
    private final CheckinService checkinService;

    public HomeController(FamilyService familyService, CheckinService checkinService) {
        this.familyService = familyService;
        this.checkinService = checkinService;
    }

    /** 首页：入口，可选择创建家庭 */
    @GetMapping("/")
    public String index() {
        return "index";
    }

    /** 创建家庭表单提交 */
    @PostMapping("/family/create")
    public String createFamily(@RequestParam String childName,
            @RequestParam(required = false) String childContact,
            RedirectAttributes ra) {
        if (childName == null || childName.isBlank()) {
            ra.addFlashAttribute("error", "请填写子女昵称");
            return "redirect:/";
        }
        Family family = familyService.createFamily(childName.trim(), childContact);
        return "redirect:/home/" + family.getAccessToken();
    }

    /** 通过访问Token进入子女端首页（日报页） */
    @GetMapping("/home/{token}")
    public String home(@PathVariable String token, Model model) {
        Optional<Family> familyOpt = familyService.findByAccessToken(token);
        if (familyOpt.isEmpty()) {
            return "redirect:/";
        }
        Family family = familyOpt.get();
        List<Parent> parents = familyService.findParents(family.getId());

        // 计算每位父母今日打卡状态、连续天数
        LocalDate today = LocalDate.now();
        int reminderHour = 21; // 简单硬编码，后面可改配置
        int pendingCount = 0;
        boolean hasBad = false;
        List<Map<String, Object>> parentCards = new ArrayList<>();
        for (Parent p : parents) {
            Map<String, Object> card = new HashMap<>();
            card.put("parent", p);
            Optional<Checkin> todayCheckin = checkinService.findTodayCheckin(p.getId());
            card.put("todayCheckin", todayCheckin.orElse(null));
            card.put("streak", familyService.calcStreakDays(p.getId()));
            if (todayCheckin.isEmpty()) {
                pendingCount++;
            }
            if (todayCheckin.isPresent() && "BAD".equals(todayCheckin.get().getMood())) {
                hasBad = true;
            }
            parentCards.add(card);
        }

        String greeting;
        if (parents.isEmpty()) {
            greeting = "欢迎使用 DailyPing，先添加一位长辈吧 ❤️";
        } else if (pendingCount == 0) {
            greeting = hasBad ? "今天有长辈感觉不舒服，建议联系一下 🌥" : "今天爸妈都报了平安，安心工作吧 ☀️";
        } else {
            greeting = "还有 " + pendingCount + " 位长辈尚未打卡";
            if (LocalDateTime.now().getHour() >= reminderHour) {
                greeting += "，可以打个电话问问 📞";
            }
        }

        model.addAttribute("family", family);
        model.addAttribute("parentCards", parentCards);
        model.addAttribute("greeting", greeting);
        model.addAttribute("today", today);
        model.addAttribute("todayStr", today.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 EEEE")));
        return "home";
    }

    /** 添加长辈表单页 */
    @GetMapping("/family/{familyId}/add-parent-form")
    public String addParentForm(@PathVariable Long familyId,
            @RequestParam String token,
            Model model) {
        Optional<Family> familyOpt = familyService.findById(familyId);
        if (familyOpt.isEmpty()
                || !familyService.findByAccessToken(token).map(f -> f.getId().equals(familyId)).orElse(false)) {
            return "redirect:/";
        }
        model.addAttribute("family", familyOpt.get());
        return "add-parent";
    }
}
