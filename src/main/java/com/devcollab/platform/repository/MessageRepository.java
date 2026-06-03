package com.devcollab.platform.repository;

import com.devcollab.platform.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    
    // Find messages where the user is either the sender or the receiver
    List<Message> findBySenderIdOrReceiverIdOrderByTimestampAsc(Long senderId, Long receiverId);
}
