package com.dailyping.controller;

import com.dailyping.model.Checkin;
import com.dailyping.model.Family;
import com.dailyping.model.Parent;
import com.dailyping.service.AIService;
import com.dailyping.service.CheckinService;
import com.dailyping.service.FamilyService;
import com.dailyping.service.QrCodeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 子女端：家庭管理、二维码查看、温馨提醒、周报、趋势。
 */
@Controller
@RequestMapping("/family")
public class FamilyController {

    private final FamilyService familyService;
    private final CheckinService checkinService;
    private final QrCodeService qrCodeService;
    private final AIService aiService;

    public FamilyController(FamilyService familyService, CheckinService checkinService,
            QrCodeService qrCodeService, AIService aiService) {
        this.familyService = familyService;
        this.checkinService = checkinService;
        this.qrCodeService = qrCodeService;
        this.aiService = aiService;
    }

    /** 添加父母 */
    @PostMapping("/{familyId}/parent")
    public String addParent(@PathVariable Long familyId,
            @RequestParam String name,
            @RequestParam String relation,
            @RequestParam String token,
            RedirectAttributes ra) {
        try {
            familyService.addParent(familyId, name.trim(), relation);
            ra.addFlashAttribute("msg", "已添加「" + name + "」的打卡二维码");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "添加失败：" + e.getMessage());
        }
        return "redirect:/home/" + token;
    }

    /** 删除父母 */
    @PostMapping("/parent/{parentId}/delete")
    public String deleteParent(@PathVariable Long parentId,
            @RequestParam String token,
            RedirectAttributes ra) {
        familyService.removeParent(parentId);
        ra.addFlashAttribute("msg", "已删除该长辈");
        return "redirect:/home/" + token;
    }

    /** 查看某位父母的二维码页面 */
    @GetMapping("/parent/{parentId}/qrcode")
    public String showQrCode(@PathVariable Long parentId,
            @RequestParam String token,
            Model model) {
        Family family = familyService.findByAccessToken(token)
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));
        // 简单校验父母属于该家庭
        Parent parent = familyService.findParents(family.getId()).stream()
                .filter(p -> p.getId().equals(parentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该长辈不属于当前家庭"));

        String url = qrCodeService.buildCheckinUrl(parent.getCheckinToken());
        String qrBase64 = qrCodeService.generateQrCodeBase64(url, 360, 360);

        model.addAttribute("parent", parent);
        model.addAttribute("family", family);
        model.addAttribute("qrCodeBase64", qrBase64);
        model.addAttribute("checkinUrl", url);
        return "qrcode";
    }

    /** 查看某位父母的历史打卡详情 */
    @GetMapping("/parent/{parentId}/history")
    public String showHistory(@PathVariable Long parentId,
            @RequestParam String token,
            Model model) {
        Family family = familyService.findByAccessToken(token)
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));
        Parent parent = familyService.findParents(family.getId()).stream()
                .filter(p -> p.getId().equals(parentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该长辈不属于当前家庭"));

        List<Checkin> checkins = checkinService.findAllCheckins(parentId);
        int streak = familyService.calcStreakDays(parentId);

        model.addAttribute("parent", parent);
        model.addAttribute("family", family);
        model.addAttribute("checkins", checkins);
        model.addAttribute("streak", streak);
        return "history";
    }

    /** 子女代打卡页面 */
    @GetMapping("/parent/{parentId}/checkin-for")
    public String checkinForForm(@PathVariable Long parentId,
            @RequestParam String token,
            Model model) {
        Family family = familyService.findByAccessToken(token)
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));
        Parent parent = familyService.findParents(family.getId()).stream()
                .filter(p -> p.getId().equals(parentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该长辈不属于当前家庭"));

        model.addAttribute("parent", parent);
        model.addAttribute("family", family);
        return "checkin-for";
    }

    /** 子女代打卡提交 */
    @PostMapping("/parent/{parentId}/checkin-for")
    public String submitCheckinFor(@PathVariable Long parentId,
            @RequestParam String token,
            @RequestParam String meal,
            @RequestParam String mood,
            @RequestParam(required = false) String note,
            RedirectAttributes ra) {
        Family family = familyService.findByAccessToken(token)
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));
        Parent parent = familyService.findParents(family.getId()).stream()
                .filter(p -> p.getId().equals(parentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该长辈不属于当前家庭"));

        checkinService.submitCheckin(parent, meal, mood, note, true);
        ra.addFlashAttribute("msg", "已代「" + parent.getName() + "」报平安");
        return "redirect:/home/" + token;
    }

    /** 温馨提醒文案页面（仅复制，不自动推送） */
    @GetMapping("/parent/{parentId}/remind")
    public String remindForm(@PathVariable Long parentId,
            @RequestParam String token,
            Model model) {
        Family family = familyService.findByAccessToken(token)
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));
        Parent parent = familyService.findParents(family.getId()).stream()
                .filter(p -> p.getId().equals(parentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该长辈不属于当前家庭"));

        String reminderText = String.format(
                "%s，今天忙不忙？别忘了扫码报个平安哦，我惦记着你呢 ❤️",
                parent.getName().endsWith("妈") || parent.getName().endsWith("爸") ? parent.getName() : "爸妈");

        model.addAttribute("parent", parent);
        model.addAttribute("family", family);
        model.addAttribute("reminderText", reminderText);
        return "remind";
    }

    /** 周报：本周（周一到今天） */
    @GetMapping("/{familyId}/weekly")
    public String weeklyReport(@PathVariable Long familyId,
            @RequestParam String token,
            Model model) {
        Family family = familyService.findByAccessToken(token)
                .filter(f -> f.getId().equals(familyId))
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));

        LocalDate today = LocalDate.now();
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1L);

        List<Parent> parents = familyService.findParents(familyId);
        Map<String, Object> parentStats = new HashMap<>();
        List<String> parentNames = new ArrayList<>();
        Map<String, List<Checkin>> parentCheckins = new HashMap<>();
        
        for (Parent p : parents) {
            parentNames.add(p.getName());
            List<Checkin> week = checkinService.findRecentCheckins(p.getId(), 7);
            parentCheckins.put(p.getName(), week);
            
            Map<String, Object> stat = new HashMap<>();
            long badCount = week.stream().filter(c -> "BAD".equals(c.getMood())).count();
            long goodCount = week.stream().filter(c -> "GOOD".equals(c.getMood())).count();
            stat.put("week", week);
            stat.put("total", week.size());
            stat.put("goodCount", goodCount);
            stat.put("badCount", badCount);
            parentStats.put(p.getName(), stat);
        }

        // AI生成拟人化周报总结
        String aiSummary = aiService.generateWeeklyReport(parentNames, parentCheckins);

        model.addAttribute("family", family);
        model.addAttribute("parents", parents);
        model.addAttribute("parentStats", parentStats);
        model.addAttribute("weekStart", monday);
        model.addAttribute("weekEnd", today);
        model.addAttribute("aiSummary", aiSummary);
        return "weekly";
    }

    /** 趋势：心情日历 + 餐食分布 */
    @GetMapping("/{familyId}/trend")
    public String trend(@PathVariable Long familyId,
            @RequestParam String token,
            Model model) {
        Family family = familyService.findByAccessToken(token)
                .filter(f -> f.getId().equals(familyId))
                .orElseThrow(() -> new IllegalArgumentException("无效的访问Token"));

        LocalDate today = LocalDate.now();

        List<Parent> parents = familyService.findParents(familyId);
        // 为每位父母构造30天心情日历 + 餐食分布统计
        List<Map<String, Object>> trendCards = new ArrayList<>();
        for (Parent p : parents) {
            Map<String, Object> card = new HashMap<>();
            card.put("parent", p);

            List<Checkin> month = checkinService.findRecentCheckins(p.getId(), 30);
            // 按日期映射，便于模板查询
            Map<LocalDate, Checkin> dateMap = new HashMap<>();
            int good = 0, ok = 0, bad = 0, pending = 0;
            int breakfast = 0, lunch = 0, dinner = 0, none = 0;
            for (Checkin c : month) {
                dateMap.put(c.getCheckinDate(), c);
                switch (c.getMood()) {
                    case "GOOD":
                        good++;
                        break;
                    case "OK":
                        ok++;
                        break;
                    case "BAD":
                        bad++;
                        break;
                }
                switch (c.getMeal()) {
                    case "BREAKFAST":
                        breakfast++;
                        break;
                    case "LUNCH":
                        lunch++;
                        break;
                    case "DINNER":
                        dinner++;
                        break;
                    case "NONE":
                        none++;
                        break;
                }
            }
            // 30天列表（从29天前到今天）
            List<Map<String, Object>> dayList = new ArrayList<>();
            for (int i = 29; i >= 0; i--) {
                LocalDate d = today.minusDays(i);
                Map<String, Object> day = new HashMap<>();
                day.put("date", d);
                day.put("str", d.toString());
                Checkin c = dateMap.get(d);
                day.put("mood", c == null ? "PENDING" : c.getMood());
                dayList.add(day);
            }
            card.put("dayList", dayList);
            card.put("good", good);
            card.put("ok", ok);
            card.put("bad", bad);
            card.put("pending", 30 - month.size());
            card.put("breakfast", breakfast);
            card.put("lunch", lunch);
            card.put("dinner", dinner);
            card.put("none", none);
            trendCards.add(card);
        }

        model.addAttribute("family", family);
        model.addAttribute("trendCards", trendCards);
        model.addAttribute("today", today);
        return "trend";
    }
}
