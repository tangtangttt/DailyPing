package com.dailyping.service;

import com.dailyping.model.Checkin;
import com.dailyping.model.Parent;
import com.dailyping.repository.CheckinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class CheckinService {

    private final CheckinRepository checkinRepo;

    public CheckinService(CheckinRepository checkinRepo) {
        this.checkinRepo = checkinRepo;
    }

    /** 查询今日是否已打卡 */
    public Optional<Checkin> findTodayCheckin(Long parentId) {
        return checkinRepo.findByParentIdAndCheckinDate(parentId, LocalDate.now());
    }

    /** 查询指定日期是否已打卡 */
    public Optional<Checkin> findCheckinOnDate(Long parentId, LocalDate date) {
        return checkinRepo.findByParentIdAndCheckinDate(parentId, date);
    }

    /** 提交打卡：若今日已存在则覆盖（父母选错可重新报） */
    @Transactional
    public Checkin submitCheckin(Parent parent, String meal, String mood, String note, boolean byChild) {
        Optional<Checkin> existing = findTodayCheckin(parent.getId());
        Checkin checkin;
        if (existing.isPresent()) {
            checkin = existing.get();
        } else {
            checkin = new Checkin();
            checkin.setParent(parent);
            checkin.setCheckinDate(LocalDate.now());
        }
        checkin.setMeal(meal);
        checkin.setMood(mood);
        checkin.setNote(note == null || note.isBlank() ? null : note.trim());
        checkin.setByChild(byChild);
        return checkinRepo.save(checkin);
    }

    public List<Checkin> findRecentCheckins(Long parentId, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        return checkinRepo.findByParentIdAndCheckinDateBetweenOrderByCheckinDateAsc(parentId, start, end);
    }

    public List<Checkin> findAllCheckins(Long parentId) {
        return checkinRepo.findByParentIdOrderByCheckinDateDesc(parentId);
    }

    /** 周报统计：返回本周打卡天数 */
    public long countCheckinsBetween(Long parentId, LocalDate start, LocalDate end) {
        return checkinRepo.countByParentIdAndCheckinDateBetween(parentId, start, end);
    }
}
