package com.dailyping.service;

import com.dailyping.model.Family;
import com.dailyping.model.Parent;
import com.dailyping.repository.CheckinRepository;
import com.dailyping.repository.FamilyRepository;
import com.dailyping.repository.ParentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class FamilyService {

    private final FamilyRepository familyRepo;
    private final ParentRepository parentRepo;
    private final CheckinRepository checkinRepo;
    private final QrCodeService qrCodeService;

    public FamilyService(FamilyRepository familyRepo, ParentRepository parentRepo,
                         CheckinRepository checkinRepo, QrCodeService qrCodeService) {
        this.familyRepo = familyRepo;
        this.parentRepo = parentRepo;
        this.checkinRepo = checkinRepo;
        this.qrCodeService = qrCodeService;
    }

    @Transactional
    public Family createFamily(String childName, String childContact) {
        Family family = new Family();
        family.setChildName(childName);
        family.setChildContact(childContact);
        family.setAccessToken(qrCodeService.generateToken());
        return familyRepo.save(family);
    }

    @Transactional
    public Parent addParent(Long familyId, String name, String relation) {
        Family family = familyRepo.findById(familyId)
                .orElseThrow(() -> new IllegalArgumentException("家庭不存在"));
        Parent parent = new Parent();
        parent.setFamily(family);
        parent.setName(name);
        parent.setRelation(relation);
        parent.setCheckinToken(qrCodeService.generateToken());
        return parentRepo.save(parent);
    }

    @Transactional
    public void removeParent(Long parentId) {
        parentRepo.deleteById(parentId);
    }

    public Optional<Family> findByAccessToken(String token) {
        return familyRepo.findByAccessToken(token);
    }

    public Optional<Family> findById(Long id) {
        return familyRepo.findById(id);
    }

    public Optional<Parent> findParentByToken(String token) {
        return parentRepo.findByCheckinToken(token);
    }

    public List<Parent> findParents(Long familyId) {
        return parentRepo.findByFamilyId(familyId);
    }

    /** 计算连续打卡天数（从今天往前数连续打卡的日数） */
    public int calcStreakDays(Long parentId) {
        int streak = 0;
        LocalDate date = LocalDate.now();
        while (true) {
            if (checkinRepo.findByParentIdAndCheckinDate(parentId, date).isPresent()) {
                streak++;
                date = date.minusDays(1);
            } else {
                break;
            }
        }
        return streak;
    }
}
