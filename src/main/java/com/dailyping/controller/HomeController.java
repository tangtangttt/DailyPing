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
        int reminderHour = 21;
        boolean isPastReminderTime = LocalDateTime.now().getHour() >= reminderHour;
        int pendingCount = 0;
        boolean hasBad = false;
        boolean hasSeriousAlert = false; // 连续2天不舒服的严重警报
        List<Map<String, Object>> parentCards = new ArrayList<>();
        
        for (Parent p : parents) {
            Map<String, Object> card = new HashMap<>();
            card.put("parent", p);
            Optional<Checkin> todayCheckin = checkinService.findTodayCheckin(p.getId());
            card.put("todayCheckin", todayCheckin.orElse(null));
            card.put("streak", familyService.calcStreakDays(p.getId()));
            
            // 检查是否未打卡
            if (todayCheckin.isEmpty()) {
                pendingCount++;
                card.put("pending", true);
                card.put("pastReminder", isPastReminderTime);
            }
            
            // 检查今天是否不舒服
            if (todayCheckin.isPresent() && "BAD".equals(todayCheckin.get().getMood())) {
                hasBad = true;
                card.put("todayBad", true);
            }
            
            // 检查连续2天不舒服
            int consecutiveBadDays = checkConsecutiveBadDays(p.getId());
            card.put("consecutiveBad", consecutiveBadDays);
            if (consecutiveBadDays >= 2) {
                hasSeriousAlert = true;
            }
            
            parentCards.add(card);
        }

        String greeting;
        if (parents.isEmpty()) {
            greeting = "欢迎使用 DailyPing，先添加一位长辈吧 ❤️";
        } else if (hasSeriousAlert) {
            greeting = "⚠️ 有长辈连续多日感觉不舒服，请尽快联系！";
        } else if (pendingCount == 0) {
            greeting = hasBad ? "今天有长辈感觉不舒服，建议联系一下 🌥" : "今天爸妈都报了平安，安心工作吧 ☀️";
        } else {
            greeting = isPastReminderTime 
                ? "还有 " + pendingCount + " 位长辈尚未打卡，已经过了提醒时间 📞" 
                : "还有 " + pendingCount + " 位长辈尚未打卡";
        }

        model.addAttribute("family", family);
        model.addAttribute("parentCards", parentCards);
        model.addAttribute("greeting", greeting);
        model.addAttribute("today", today);
        model.addAttribute("todayStr", today.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 EEEE")));
        model.addAttribute("isPastReminderTime", isPastReminderTime);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("hasSeriousAlert", hasSeriousAlert);
        return "home";
    }

    /** 检查连续不舒服的天数 */
    private int checkConsecutiveBadDays(Long parentId) {
        int count = 0;
        LocalDate date = LocalDate.now();
        while (true) {
            Optional<Checkin> checkin = checkinService.findCheckinOnDate(parentId, date);
            if (checkin.isPresent() && "BAD".equals(checkin.get().getMood())) {
                count++;
                date = date.minusDays(1);
            } else {
                break;
            }
        }
        return count;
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
