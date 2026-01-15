package com.lab.task;

import com.lab.entity.UserBirthday;
import com.lab.service.BirthdayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 生日定时任务
 *
 * @author lab
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BirthdayScheduler {

    private final BirthdayService birthdayService;

    /**
     * 每日0点执行，扫描当日寿星
     * cron = "0 0 0 * * ?" 表示每天0点0分0秒执行
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void scanTodayBirthdays() {
        log.info("开始扫描今日寿星...");

        try {
            List<UserBirthday> todayBirthdays = birthdayService.getTodayBirthdays();
            log.info("今日寿星数量: {}", todayBirthdays.size());

            // TODO: 可以在这里添加通知功能
            // 例如：发送系统通知、发送邮件等

            for (UserBirthday birthday : todayBirthdays) {
                log.info("寿星: userId={}, 生日={}/{}",
                    birthday.getUserId(),
                    birthday.getBirthdayMonth(),
                    birthday.getBirthdayDay());
            }

            log.info("今日寿星扫描完成");
        } catch (Exception e) {
            log.error("扫描今日寿星失败", e);
        }
    }

    /**
     * 测试方法：手动触发扫描
     * 可以通过API调用此方法进行测试
     */
    public void manualScan() {
        log.info("手动触发扫描今日寿星...");
        scanTodayBirthdays();
    }
}
