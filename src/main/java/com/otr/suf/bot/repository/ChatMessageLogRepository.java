package com.otr.suf.bot.repository;

import com.otr.suf.bot.entity.ChatMessageLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageLogRepository extends JpaRepository<ChatMessageLog, Long> {
}


