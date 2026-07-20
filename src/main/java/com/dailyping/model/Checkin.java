package com.dailyping.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 一次打卡记录。
 */
@Data
@Entity
public class Checkin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "parent_id", nullable = false)
    private Parent parent;

    /** 打卡日期（按天唯一） */
    @Column(nullable = false)
    private LocalDate checkinDate = LocalDate.now();

    /** 吃了什么：BREAKFAST / LUNCH / DINNER / NONE */
    @Column(nullable = false)
    private String meal;

    /** 感觉：GOOD / OK / BAD */
    @Column(nullable = false)
    private String mood;

    /** 备注（可选） */
    private String note;

    /** 是否由子女代打卡 */
    @Column(nullable = false)
    private Boolean byChild = false;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
