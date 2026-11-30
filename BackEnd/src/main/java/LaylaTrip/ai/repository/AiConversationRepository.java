package LaylaTrip.ai.repository;

import LaylaTrip.ai.entity.AiConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiConversationRepository
        extends JpaRepository<AiConversation, Long> {

    List<AiConversation> findByUser_IdOrderByIdDesc(Long userId);
}