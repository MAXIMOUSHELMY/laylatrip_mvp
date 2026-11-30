package LaylaTrip.ai.repository;

import LaylaTrip.ai.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByConversation_IdOrderByIdAsc(
            Long conversationId
    );
}